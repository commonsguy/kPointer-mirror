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

import kotlinx.serialization.json.Json

/** JSON decoder shared by the fixture loaders; rejects unknown keys so schema drift surfaces as a test failure. */
private val fixtureJson: Json = Json { ignoreUnknownKeys = false }

/**
 * Loads the `syntax/parsing` conformance fixtures embedded by the `generateConformanceFixtures` build task.
 *
 * @return The decoded parsing fixtures.
 */
internal fun loadSyntaxParseFixtures(): List<SyntaxParseFixture> =
  ConformanceFixtures.syntax["parsing"]?.let { fixtureJson.decodeFromString<List<SyntaxParseFixture>>(it) }
    ?: error("syntax/parsing conformance fixtures not found")

/**
 * Loads the `syntax/relative-compute` conformance fixtures embedded by the `generateConformanceFixtures` build task.
 *
 * @return The decoded relative-compute fixtures.
 */
internal fun loadRelativeComputeFixtures(): List<RelativeComputeFixture> =
  ConformanceFixtures.syntax["relative-compute"]?.let { fixtureJson.decodeFromString<List<RelativeComputeFixture>>(it) }
    ?: error("syntax/relative-compute conformance fixtures not found")

/**
 * Loads the `syntax/relative-apply` conformance fixtures embedded by the `generateConformanceFixtures` build task.
 *
 * @return The decoded relative-apply fixtures.
 */
internal fun loadRelativeApplyFixtures(): List<RelativeApplyFixture> =
  ConformanceFixtures.syntax["relative-apply"]?.let { fixtureJson.decodeFromString<List<RelativeApplyFixture>>(it) }
    ?: error("syntax/relative-apply conformance fixtures not found")
