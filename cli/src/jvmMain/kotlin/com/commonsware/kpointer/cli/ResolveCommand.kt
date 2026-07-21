/*
 Copyright 2026 Mark L. Murphy

 Licensed under the Apache License, Version 2.0 (the "License");
 you may not use this file except in compliance with the License.
 You may obtain a copy of the License at

     http://www.apache.org/licenses/LICENSE-2.0

 Unless required by applicable law or agreed to in writing, software
 distributed under the License is distributed on an "AS IS" BASIS,
 WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 See the License for the specific language governing permissions and
 limitations under the License.
*/

package com.commonsware.kpointer.cli

import com.commonsware.kpointer.KPointer
import com.commonsware.kpointer.KPointerException
import com.commonsware.kpointer.adapter.KpaAccessError
import com.commonsware.kpointer.adapter.KpaElement
import com.commonsware.kpointer.adapter.KpaList
import com.commonsware.kpointer.adapter.KpaStruct
import com.commonsware.kpointer.adapter.canonicalErrorCode
import com.commonsware.kpointer.adapter.get
import com.commonsware.kpointer.canonicalErrorCode
import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.ProgramResult
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.help
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.help
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.choice
import com.github.ajalt.clikt.parameters.types.path
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.extension
import kotlinx.serialization.json.Json

/**
 * Resolves a JSON Pointer against a document and reports the outcome.
 *
 * Five outcomes are possible, each with a distinct exit code and output stream:
 * - **resolved** (exit 0): the pointer identified a value; the canonical rendering is written to stdout.
 * - **absent** (exit 0): the pointer is valid but the key or index is missing; `(absent)` is written to stdout.
 * - **error** (exit 2): a [KPointerException] or [KpaAccessError] was raised; the error code and message are written to
 *   stderr.
 * - **invalid-input** (exit 3): the document root is a primitive rather than a struct or list.
 * - **crash** (exit 3): any other throwable (e.g. a malformed document); the stack trace is written to stderr.
 */
internal class ResolveCommand : CliktCommand(name = "resolve") {
  private companion object {
    const val EXIT_INVALID = 3
  }

  private val pointer: String by
    argument(name = "POINTER")
      .help("JSON Pointer (RFC 6901), URI fragment, or JavaScript access path to resolve against the document.")

  private val document: Path? by
    option("--document", "-d", metavar = "FILE")
      .help(
        "Document file to resolve against (JSON, YAML, XML, or HTML). " +
          "Reads from stdin if omitted; format defaults to json when reading from stdin."
      )
      .path(mustExist = true, canBeFile = true, canBeDir = false)

  private val format: DocumentFormat? by
    option("--format", metavar = "FORMAT")
      .help(
        "Document format: json, yaml, xml, or html. " +
          "Inferred from the --document file extension when omitted; defaults to json for stdin."
      )
      .choice(
        "html" to DocumentFormat.HTML,
        "json" to DocumentFormat.JSON,
        "xml" to DocumentFormat.XML,
        "yaml" to DocumentFormat.YAML,
      )

  private val useJson: Boolean by
    option("--json")
      .flag()
      .help(
        "Output a JSON envelope to stdout for every outcome (machine-readable comparison mode). " +
          "The envelope always goes to stdout; exit codes are identical to human mode."
      )

  override fun help(context: Context): String = "Resolve a JSON Pointer against a document and report the outcome."

  @Suppress("detekt:TooGenericExceptionCaught")
  override fun run() {
    val effectiveFormat = resolveFormat()

    try {
      runResolve(effectiveFormat)
    } catch (e: ProgramResult) {
      throw e
    } catch (e: Throwable) {
      if (useJson) {
        echoReport(ResolveReport.Crash(exception = e::class.simpleName ?: "Unknown", message = e.message ?: ""))
      } else {
        echo(e.stackTraceToString(), err = true)
      }
      throw ProgramResult(EXIT_INVALID)
    }
  }

  private fun resolveFormat(): DocumentFormat =
    format
      ?: document?.extension?.takeIf { it.isNotEmpty() }?.let { DocumentFormat.fromExtension(it) }
      ?: DocumentFormat.JSON

  private fun echoReport(report: ResolveReport) {
    echo(Json.encodeToString(ResolveReport.serializer(), report))
  }

  private fun parsePointerOrThrow(): KPointer =
    try {
      KPointer.from(pointer)
    } catch (e: KPointerException) {
      val errorCode = e.canonicalErrorCode()
      val message = e.message ?: ""

      if (useJson) {
        echoReport(ResolveReport.Error(errorCode = errorCode, message = message))
      } else {
        echo("$errorCode: $message", err = true)
      }
      throw ProgramResult(2)
    }

  @Suppress("detekt:InstanceOfCheckForException", "detekt:TooGenericExceptionCaught")
  private fun resolveValueOrThrow(root: KpaElement, kpointer: KPointer): KpaElement? =
    try {
      when (root) {
        is KpaStruct -> root[kpointer]
        is KpaList -> root[kpointer]
        else -> error("unreachable: root type already validated above")
      }
    } catch (e: RuntimeException) {
      when {
        e is KpaAccessError -> {
          val errorCode = e.canonicalErrorCode()
          val message = e.message ?: ""

          if (useJson) {
            echoReport(ResolveReport.Error(errorCode = errorCode, message = message))
          } else {
            echo("$errorCode: $message", err = true)
          }
          throw ProgramResult(2)
        }
        else -> throw e
      }
    }

  private fun runResolve(effectiveFormat: DocumentFormat) {
    val text = document?.let { Files.readString(it) } ?: System.`in`.bufferedReader().readText()
    val root = DocumentParser.parse(effectiveFormat, text)

    if (root !is KpaStruct && root !is KpaList) {
      val message = "Document root must be a struct or list, not a primitive value."

      if (useJson) {
        echoReport(ResolveReport.InvalidInput(message))
      } else {
        echo(message, err = true)
      }
      throw ProgramResult(EXIT_INVALID)
    }

    val kpointer = parsePointerOrThrow()
    val resolved = resolveValueOrThrow(root, kpointer)

    if (resolved == null) {
      if (useJson) {
        echoReport(ResolveReport.Absent)
      } else {
        echo("(absent)")
      }
    } else {
      if (useJson) {
        echoReport(ResolveReport.Resolved(ResolvedRenderer.renderModel(resolved)))
      } else {
        echo(ResolvedRenderer.renderHuman(resolved))
      }
    }
  }
}
