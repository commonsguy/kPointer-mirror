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

import com.github.ajalt.clikt.testing.test
import de.infix.testBalloon.framework.core.testSuite
import io.github.optimumcode.json.schema.JsonSchema
import io.github.optimumcode.json.schema.SchemaType
import io.github.optimumcode.json.schema.ValidationError
import io.kotest.matchers.collections.shouldBeEmpty
import java.nio.file.Files
import kotlin.io.path.writeText
import kotlinx.serialization.json.Json

private val PASSING_FIXTURE_JSON =
  """
  {
    "schema": "https://kpointer.commonsware.com/conformance/syntax/parsing.schema.json",
    "version": "0.1.0",
    "cases": [
      {
        "name": "root-pointer",
        "input": "",
        "encoding": "rfc6901",
        "expect": {
          "type": "success",
          "rfc6901": "",
          "fragment": "#",
          "dotNotation": ".",
          "depth": 0,
          "isRoot": true
        }
      }
    ]
  }
  """
    .trimIndent()

private val FAILING_FIXTURE_JSON =
  """
  {
    "schema": "https://kpointer.commonsware.com/conformance/syntax/parsing.schema.json",
    "version": "0.1.0",
    "cases": [
      {
        "name": "wrong-rfc6901",
        "input": "/foo",
        "encoding": "rfc6901",
        "expect": {
          "type": "success",
          "rfc6901": "/bar",
          "fragment": "#/foo",
          "dotNotation": "foo",
          "depth": 1,
          "isRoot": false
        }
      }
    ]
  }
  """
    .trimIndent()

private fun validate(reportJson: String): List<ValidationError> {
  val schema = JsonSchema.fromDefinition(FullReportSchemaFixture.schema, SchemaType.DRAFT_2020_12)
  val report = Json.parseToJsonElement(reportJson)
  val errors = mutableListOf<ValidationError>()

  schema.validate(report) { errors.add(it) }

  return errors
}

val FullReportSchemaSuite by testSuite {
  test("full-report without a manifest validates against the published schema") {
    val dir = Files.createTempDirectory("kpointer-test")
    val file = dir.resolve("fixture.json")

    file.writeText(PASSING_FIXTURE_JSON)

    val result = KPointerCommand().test(listOf("conformance", "--full-report", file.toString()))

    validate(result.stdout).shouldBeEmpty()
    dir.toFile().deleteRecursively()
  }

  test("full-report with failures validates against the published schema") {
    val dir = Files.createTempDirectory("kpointer-test")
    val file = dir.resolve("fixture.json")

    file.writeText(FAILING_FIXTURE_JSON)

    val result = KPointerCommand().test(listOf("conformance", "--full-report", file.toString()))

    validate(result.stdout).shouldBeEmpty()
    dir.toFile().deleteRecursively()
  }

  test("full-report with a manifest validates against the published schema") {
    val dir = Files.createTempDirectory("kpointer-test")
    val fixture = dir.resolve("fixture.json")
    val manifest = dir.resolve("manifest.json")

    fixture.writeText(PASSING_FIXTURE_JSON)
    manifest.writeText(
      """
      {
        "manifestFormat": "1.0",
        "suiteVersion": "0.1.0",
        "files": [
          { "path": "fixture.json", "version": "0.1.0", "caseCount": 1 }
        ]
      }
      """
        .trimIndent()
    )

    val result = KPointerCommand().test(listOf("conformance", "--full-report", dir.toString()))

    validate(result.stdout).shouldBeEmpty()
    dir.toFile().deleteRecursively()
  }

  test("full-report with a manifest mismatch validates against the published schema") {
    val dir = Files.createTempDirectory("kpointer-test")
    val fixture = dir.resolve("fixture.json")
    val manifest = dir.resolve("manifest.json")

    fixture.writeText(PASSING_FIXTURE_JSON)
    manifest.writeText(
      """
      {
        "manifestFormat": "1.0",
        "suiteVersion": "0.1.0",
        "files": [
          { "path": "fixture.json", "version": "0.1.0", "caseCount": 2 }
        ]
      }
      """
        .trimIndent()
    )

    val result = KPointerCommand().test(listOf("conformance", "--full-report", dir.toString()))

    validate(result.stdout).shouldBeEmpty()
    dir.toFile().deleteRecursively()
  }
}
