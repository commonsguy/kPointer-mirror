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
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/** JSON decoder shared by the fixture loaders; rejects unknown keys so schema drift surfaces as a test failure. */
private val fixtureJson: Json = Json { ignoreUnknownKeys = false }

private fun syntaxCases(name: String) =
  ConformanceFixtures.syntax[name]?.let { Json.parseToJsonElement(it).jsonObject["cases"]?.jsonArray }
    ?: error("syntax/$name conformance fixtures not found")

/** Loads the `syntax/parsing` conformance fixtures embedded by the `generateConformanceFixtures` build task. */
internal fun loadSyntaxParseFixtures(): List<SyntaxParseFixture> =
  fixtureJson.decodeFromJsonElement(syntaxCases("parsing"))

/** Loads the `syntax/js-access-path` conformance fixtures embedded by the `generateConformanceFixtures` build task. */
internal fun loadJsAccessPathFixtures(): List<SyntaxParseFixture> =
  fixtureJson.decodeFromJsonElement(syntaxCases("js-access-path"))

/**
 * Loads the `syntax/relative-compute` conformance fixtures embedded by the `generateConformanceFixtures` build task.
 */
internal fun loadRelativeComputeFixtures(): List<RelativeComputeFixture> =
  fixtureJson.decodeFromJsonElement(syntaxCases("relative-compute"))

/** Loads the `syntax/relative-apply` conformance fixtures embedded by the `generateConformanceFixtures` build task. */
internal fun loadRelativeApplyFixtures(): List<RelativeApplyFixture> =
  fixtureJson.decodeFromJsonElement(syntaxCases("relative-apply"))

/** Loads the `algorithm/resolve` conformance fixtures embedded by the `generateConformanceFixtures` build task. */
internal fun loadAlgorithmResolveFixtures(): List<AlgorithmResolveFixture> =
  ConformanceFixtures.algorithm["resolve"]?.let { AlgorithmResolveConformanceRunner.parseFixtures(it) }
    ?: error("algorithm/resolve conformance fixtures not found")

/** Loads the `algorithm/mutate` conformance fixtures embedded by the `generateConformanceFixtures` build task. */
internal fun loadAlgorithmMutateFixtures(): List<AlgorithmMutateFixture> =
  ConformanceFixtures.algorithm["mutate"]?.let { AlgorithmMutateConformanceRunner.parseFixtures(it) }
    ?: error("algorithm/mutate conformance fixtures not found")
