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
import io.kotest.matchers.shouldBe
import java.nio.file.Files
import java.nio.file.Path
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

private val GOLDEN_EXAMPLE = Path.of("../conformance/full-report.example.json")

/**
 * Normalizes environment-dependent parts of a `--full-report` document so that a golden example generated from one
 * working directory can be compared against a freshly regenerated report from another: `tool.version` (the only field
 * that varies between builds) is blanked, and each file entry's `path` is canonicalized to start at
 * `syntax/`/`algorithm/`, discarding any `conformance/`-relative prefix the invocation happened to use.
 */
private fun JsonElement.normalizedForComparison(): JsonElement {
  val root = jsonObject
  val tool = root.getValue("tool").jsonObject
  val files = root.getValue("files").jsonArray

  return buildJsonObject {
    root.forEach { (key, value) ->
      when (key) {
        "tool" ->
          put(
            "tool",
            buildJsonObject {
              tool.forEach { (toolKey, toolValue) -> if (toolKey != "version") put(toolKey, toolValue) }
              put("version", JsonPrimitive("blanked"))
            },
          )

        "files" -> put("files", files.canonicalizedPaths())
        else -> put(key, value)
      }
    }
  }
}

private fun JsonArray.canonicalizedPaths(): JsonArray = buildJsonArray {
  forEach { fileEntry ->
    val fields = fileEntry.jsonObject

    add(
      buildJsonObject {
        fields.forEach { (key, value) ->
          if (key == "path") {
            put("path", value.jsonPrimitive.content.substringAfter("conformance/"))
          } else {
            put(key, value)
          }
        }
      }
    )
  }
}

val FullReportGoldenSuite by testSuite {
  test("the committed golden example matches freshly regenerated --full-report output") {
    val golden = Json.parseToJsonElement(Files.readString(GOLDEN_EXAMPLE))

    val result =
      KPointerCommand()
        .test(listOf("conformance", "--full-report=", "../conformance/syntax", "../conformance/algorithm"))
    val fresh = Json.parseToJsonElement(result.stdout)

    golden.normalizedForComparison() shouldBe fresh.normalizedForComparison()
  }
}
