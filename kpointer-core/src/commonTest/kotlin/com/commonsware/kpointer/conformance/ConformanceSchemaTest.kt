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

/**
 * Validates every conformance fixture file against its corresponding JSON Schema, ensuring that the
 * schemas and the Kotlin fixture models remain structurally consistent.
 */
val ConformanceSchemaSuite by testSuite {
  data class Case(val dir: String, val name: String)

  listOf(
      Case("algorithm", "mutate"),
      Case("algorithm", "resolve"),
      Case("syntax", "parsing"),
      Case("syntax", "relative-apply"),
      Case("syntax", "relative-compute"),
    )
    .forEach { (dir, name) ->
      test("schema: $dir/$name") {
        val schemaJson =
          ConformanceFixtures.schemas["$dir/$name"] ?: error("schema not found: $dir/$name")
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
}
