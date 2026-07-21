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

package com.commonsware.kpointer.conformance

import de.infix.testBalloon.framework.core.testSuite
import io.github.optimumcode.json.schema.JsonSchema
import io.github.optimumcode.json.schema.SchemaType
import io.github.optimumcode.json.schema.ValidationError
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

private val SHARED_ELEMENT_DEFS =
  setOf(
    "element",
    "string-element",
    "boolean-element",
    "long-element",
    "double-element",
    "null-element",
    "struct-element",
    "list-element",
  )

/**
 * Validates every conformance fixture file against its corresponding JSON Schema, ensuring that the schemas and the
 * Kotlin fixture models remain structurally consistent. Also verifies that schema definitions expected to be identical
 * across multiple schemas have not drifted.
 */
val ConformanceSchemaSuite by testSuite {
  // Local to this test suite lambda, so it cannot leak as public API despite lacking a visibility
  // modifier — Kotlin does not allow `private` on a local class.
  @Suppress("ForbiddenPublicDataClass") data class Case(val dir: String, val name: String)

  listOf(
      Case("algorithm", "mutate"),
      Case("algorithm", "resolve"),
      Case("syntax", "parsing"),
      Case("syntax", "js-access-path"),
      Case("syntax", "relative-apply"),
      Case("syntax", "relative-compute"),
    )
    .forEach { (dir, name) ->
      test("schema: $dir/$name") {
        val schemaJson = ConformanceFixtures.schemas["$dir/$name"] ?: error("schema not found: $dir/$name")
        val fixtureJson =
          when (dir) {
            "algorithm" -> ConformanceFixtures.algorithm[name]
            "syntax" -> ConformanceFixtures.syntax[name]
            else -> error("unknown fixture dir: $dir")
          } ?: error("fixture not found: $dir/$name")

        val schema = JsonSchema.fromDefinition(schemaJson, SchemaType.DRAFT_2020_12)
        val fixture = Json.parseToJsonElement(fixtureJson)
        val errors = mutableListOf<ValidationError>()
        val valid = schema.validate(fixture) { errors.add(it) }

        errors.shouldBeEmpty()
        valid shouldBe true
      }
    }

  listOf(
      Case("algorithm", "mutate"),
      Case("algorithm", "resolve"),
      Case("syntax", "parsing"),
      Case("syntax", "js-access-path"),
      Case("syntax", "relative-apply"),
      Case("syntax", "relative-compute"),
    )
    .forEach { (dir, name) ->
      test("unique names: $dir/$name") {
        val fixtureJson =
          when (dir) {
            "algorithm" -> ConformanceFixtures.algorithm[name]
            "syntax" -> ConformanceFixtures.syntax[name]
            else -> error("unknown fixture dir: $dir")
          } ?: error("fixture not found: $dir/$name")

        val names =
          (Json.parseToJsonElement(fixtureJson).jsonObject["cases"]?.jsonArray
              ?: error("fixture $dir/$name missing 'cases' array"))
            .map { it.jsonObject["name"]?.jsonPrimitive?.content ?: error("fixture item missing 'name' field") }
        val duplicates = names.groupBy { it }.filter { it.value.size > 1 }.keys

        duplicates.shouldBeEmpty()
      }
    }

  test("element ${'$'}defs are identical between resolve and mutate schemas") {
    val resolveDefs =
      Json.parseToJsonElement(
          ConformanceFixtures.schemas["algorithm/resolve"] ?: error("schema not found: algorithm/resolve")
        )
        .jsonObject["\$defs"]
        ?.jsonObject ?: error("no \${'$'}defs in algorithm/resolve schema")

    val mutateDefs =
      Json.parseToJsonElement(
          ConformanceFixtures.schemas["algorithm/mutate"] ?: error("schema not found: algorithm/mutate")
        )
        .jsonObject["\$defs"]
        ?.jsonObject ?: error("no \${'$'}defs in algorithm/mutate schema")

    for (key in SHARED_ELEMENT_DEFS) {
      val resolveEntry = resolveDefs[key] ?: error("missing '${'$'}key' in algorithm/resolve \${'$'}defs")
      val mutateEntry = mutateDefs[key] ?: error("missing '${'$'}key' in algorithm/mutate \${'$'}defs")

      resolveEntry shouldBe mutateEntry
    }
  }
}
