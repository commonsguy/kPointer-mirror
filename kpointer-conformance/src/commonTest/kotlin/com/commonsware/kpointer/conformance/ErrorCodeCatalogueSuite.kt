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

/**
 * Validates `conformance/error-codes.json`, the machine-readable registry of every canonical `KP-XXXX` error code,
 * against its own schema, and cross-checks it against the codes the conformance suite actually exercises so the two
 * cannot silently drift apart.
 */
val ErrorCodeCatalogueSuite by testSuite {
  test("schema: error-codes") {
    val schema = JsonSchema.fromDefinition(ConformanceFixtures.errorCodesSchema, SchemaType.DRAFT_2020_12)
    val fixture = Json.parseToJsonElement(ConformanceFixtures.errorCodes)
    val errors = mutableListOf<ValidationError>()
    val valid = schema.validate(fixture) { errors.add(it) }

    errors.shouldBeEmpty()
    valid shouldBe true
  }

  test("unique codes") {
    val codes =
      Json.parseToJsonElement(ConformanceFixtures.errorCodes).jsonObject["cases"]!!.jsonArray.map {
        it.jsonObject["code"]!!.jsonPrimitive.content
      }
    val duplicates = codes.groupBy { it }.filter { it.value.size > 1 }.keys

    duplicates.shouldBeEmpty()
  }

  test("registry exactly matches the codes used across all conformance fixtures") {
    val registryCodes =
      Json.parseToJsonElement(ConformanceFixtures.errorCodes)
        .jsonObject["cases"]!!
        .jsonArray
        .map { it.jsonObject["code"]!!.jsonPrimitive.content }
        .toSet()

    val fixtureCodes =
      (ConformanceFixtures.syntax.values + ConformanceFixtures.algorithm.values)
        .flatMap { text ->
          Json.parseToJsonElement(text).jsonObject["cases"]!!.jsonArray.mapNotNull {
            it.jsonObject["expect"]?.jsonObject?.get("errorCode")?.jsonPrimitive?.content
          }
        }
        .toSet()

    fixtureCodes shouldBe registryCodes
  }
}
