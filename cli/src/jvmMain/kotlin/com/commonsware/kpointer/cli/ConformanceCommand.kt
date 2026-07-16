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

import com.commonsware.kpointer.conformance.ConformanceCapabilities
import com.commonsware.kpointer.conformance.ConformanceDispatcher
import com.commonsware.kpointer.conformance.ConformanceResult
import com.commonsware.kpointer.conformance.ManifestValidationResult
import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.ProgramResult
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.help
import com.github.ajalt.clikt.parameters.arguments.multiple
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.help
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.optionalValue
import com.github.ajalt.clikt.parameters.types.path
import java.nio.file.Files
import java.nio.file.Path
import kotlinx.serialization.json.Json

private const val EXIT_CASE_FAILURE = 1
private const val EXIT_MANIFEST_MISMATCH = 4

/**
 * Runs the conformance suite against one or more user-supplied paths (files or directory trees) and reports results.
 */
internal class ConformanceCommand : CliktCommand(name = "conformance") {
  /** Default root scanned when no positional argument is provided. */
  val defaultRoot: Path = Path.of("conformance")

  override fun help(context: Context): String =
    "Run conformance fixtures. Positional arguments are filesystem paths to JSON fixture files or " +
      "directories containing them (searched recursively). Defaults to ./conformance."

  private val paths: List<Path> by
    argument(name = "PATH")
      .help("Files or directories containing conformance fixtures (JSON).")
      .path(mustExist = false)
      .multiple()

  private val noDotNotation: Boolean by
    option("--no-dot-notation")
      .flag()
      .help("Declare no support for dot-notation; dot-notation cases are skipped rather than tested.")

  private val fullReport: String? by
    option("--full-report", metavar = "PATH")
      .optionalValue("")
      .help(
        "Emit a machine-readable JSON report. Without a value, writes to stdout. " +
          "With a path (--full-report=<path>), writes to that file. " +
          "Suppresses human-readable output."
      )

  override fun run() {
    val inputs = paths.ifEmpty { listOf(defaultRoot) }
    val files = ConformancePathResolver.resolveJsonFiles(inputs)
    val capabilities = ConformanceCapabilities(dotNotation = !noDotNotation)
    val manifestResult = ConformanceManifestChecker.validate(inputs)
    val manifestOk = manifestResult?.ok ?: true
    val outcome = runFixtures(files, capabilities)

    if (fullReport != null) {
      writeFullReport(outcome, manifestResult, manifestOk)
    } else {
      printHumanReport(outcome, manifestResult, manifestOk)
    }

    if (!manifestOk) throw ProgramResult(EXIT_MANIFEST_MISMATCH)
    if (!outcome.ok) throw ProgramResult(EXIT_CASE_FAILURE)
  }

  private fun runFixtures(files: List<Path>, capabilities: ConformanceCapabilities): RunOutcome {
    var total = 0
    var passedCount = 0
    var skippedCount = 0
    val failures = mutableListOf<Triple<String, Path, ConformanceResult.Failed>>()
    val reportFiles = mutableListOf<ReportFile>()

    files.forEach { file ->
      val text = Files.readString(file)
      val fileResult = ConformanceDispatcher.dispatch(text, capabilities) ?: return@forEach
      val reportCases = mutableListOf<ReportCase>()

      fileResult.cases.forEach { result ->
        total++

        when (result) {
          is ConformanceResult.Passed -> {
            passedCount++
            reportCases.add(ReportCase(name = result.name, status = "pass"))
          }

          is ConformanceResult.Failed -> {
            failures.add(Triple(result.name, file, result))
            reportCases.add(
              ReportCase(name = result.name, status = "fail", expected = result.expected, actual = result.actual)
            )
          }

          is ConformanceResult.Skipped -> {
            skippedCount++
            reportCases.add(ReportCase(name = result.name, status = "skip"))
          }
        }
      }

      reportFiles.add(
        ReportFile(
          path = file.toString(),
          schema = fileResult.schema,
          version = fileResult.version,
          cases = reportCases,
        )
      )
    }

    return RunOutcome(
      total = total,
      passedCount = passedCount,
      skippedCount = skippedCount,
      failures = failures,
      reportFiles = reportFiles,
    )
  }

  private fun writeFullReport(outcome: RunOutcome, manifestResult: ManifestValidationResult?, manifestOk: Boolean) {
    val version = KPointerCommand::class.java.getPackage()?.implementationVersion ?: "dev"
    val report =
      ConformanceReport(
        reportFormat = "1.0",
        tool = ReportTool(name = "kPointer", version = version),
        summary =
          ReportSummary(
            total = outcome.total,
            passed = outcome.passedCount,
            failed = outcome.failed,
            skipped = outcome.skippedCount,
            ok = outcome.ok && manifestOk,
          ),
        files = outcome.reportFiles,
        manifest = manifestResult.toReportManifest(),
      )

    val json = Json { prettyPrint = true }
    val jsonText = json.encodeToString(report)

    if (fullReport!!.isEmpty()) {
      echo(jsonText)
    } else {
      Files.writeString(Path.of(fullReport!!), jsonText)
    }
  }

  private fun printHumanReport(outcome: RunOutcome, manifestResult: ManifestValidationResult?, manifestOk: Boolean) {
    val skippedMsg = if (outcome.skippedCount > 0) ", ${outcome.skippedCount} skipped" else ""

    if (outcome.ok) {
      echo("${outcome.passedCount}/${outcome.total} tests passed$skippedMsg.")
    } else {
      echo("${outcome.passedCount}/${outcome.total} tests passed, ${outcome.failed} failed$skippedMsg.", err = true)
      echo("", err = true)

      outcome.failures.forEach { (name, file, result) ->
        echo("FAILED: $name", err = true)
        echo("  file:     $file", err = true)
        echo("  expected: ${result.expected}", err = true)
        echo("  actual:   ${result.actual}", err = true)
      }
    }

    if (manifestResult != null && !manifestOk) {
      echo("", err = true)
      echo("MANIFEST MISMATCH:", err = true)
      manifestResult.missingFiles.forEach { echo("  missing:    $it", err = true) }
      manifestResult.unexpectedFiles.forEach { echo("  unexpected: $it", err = true) }
      manifestResult.countMismatches.forEach {
        echo("  count mismatch: ${it.path} (expected ${it.expected}, actual ${it.actual})", err = true)
      }
    }
  }

  /** Aggregate outcome of dispatching every discovered fixture file's cases. */
  private class RunOutcome(
    val total: Int,
    val passedCount: Int,
    val skippedCount: Int,
    val failures: List<Triple<String, Path, ConformanceResult.Failed>>,
    val reportFiles: List<ReportFile>,
  ) {
    val failed: Int = failures.size
    val ok: Boolean = failed == 0
  }
}
