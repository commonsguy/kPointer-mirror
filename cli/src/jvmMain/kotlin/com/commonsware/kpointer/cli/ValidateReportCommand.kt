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

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.ProgramResult
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.help
import com.github.ajalt.clikt.parameters.types.path
import io.github.optimumcode.json.schema.JsonSchema
import io.github.optimumcode.json.schema.SchemaType
import java.nio.file.Files
import java.nio.file.Path
import kotlinx.serialization.json.Json

private const val EXIT_SCHEMA_VIOLATION = 1

/**
 * Validates a `kpointer conformance --full-report` JSON file against the published `full-report.schema.json`, so a
 * foreign runner's own report output can be checked without reimplementing the schema.
 */
internal class ValidateReportCommand : CliktCommand(name = "validate-report") {
  override fun help(context: Context): String =
    "Validate a --full-report JSON file against the published full-report.schema.json."

  private val report: Path by
    argument(name = "REPORT")
      .help("Path to a JSON file produced by 'kpointer conformance --full-report'.")
      .path(mustExist = true, canBeFile = true, canBeDir = false)

  override fun run() {
    val schema = JsonSchema.fromDefinition(FullReportSchemaFixture.schema, SchemaType.DRAFT_2020_12)
    val reportElement = Json.parseToJsonElement(Files.readString(report))
    val errors = mutableListOf<String>()

    schema.validate(reportElement) { errors.add("${it.objectPath}: ${it.message}") }

    if (errors.isNotEmpty()) {
      errors.forEach { echo(it, err = true) }
      throw ProgramResult(EXIT_SCHEMA_VIOLATION)
    }

    echo("$report is valid.")
  }
}
