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
import io.kotest.matchers.shouldBe

val ConformanceManifestBuilderSuite by testSuite {
  test("builds entries with correct version and case count") {
    val entries =
      mapOf(
        "algorithm/mutate.json" to
          """{"schema":"https://example.com/mutate.json","version":"0.1.0","cases":[{},{},{}]}""",
        "syntax/parsing.json" to """{"schema":"https://example.com/parsing.json","version":"0.2.0","cases":[{},{}]}""",
      )

    val manifest = ConformanceManifestBuilder.build(entries, suiteVersion = "0.2.0")

    manifest.manifestFormat shouldBe "1.0"
    manifest.suiteVersion shouldBe "0.2.0"
    manifest.files shouldBe
      listOf(
        ConformanceManifestEntry(path = "algorithm/mutate.json", version = "0.1.0", caseCount = 3),
        ConformanceManifestEntry(path = "syntax/parsing.json", version = "0.2.0", caseCount = 2),
      )
  }

  test("sorts files by path regardless of input order") {
    val entries =
      mapOf(
        "syntax/relative-compute.json" to """{"version":"0.1.0","cases":[]}""",
        "algorithm/resolve.json" to """{"version":"0.1.0","cases":[]}""",
        "algorithm/mutate.json" to """{"version":"0.1.0","cases":[]}""",
      )

    val manifest = ConformanceManifestBuilder.build(entries, suiteVersion = "0.2.0")

    manifest.files.map { it.path } shouldBe
      listOf("algorithm/mutate.json", "algorithm/resolve.json", "syntax/relative-compute.json")
  }

  test("throws when a fixture is missing the version property") {
    val entries = mapOf("syntax/parsing.json" to """{"cases":[]}""")

    val result = runCatching { ConformanceManifestBuilder.build(entries, suiteVersion = "0.2.0") }

    result.isFailure shouldBe true
    result.exceptionOrNull()?.message?.contains("missing 'version'") shouldBe true
  }

  test("throws when a fixture is missing the cases property") {
    val entries = mapOf("syntax/parsing.json" to """{"version":"0.1.0"}""")

    val result = runCatching { ConformanceManifestBuilder.build(entries, suiteVersion = "0.2.0") }

    result.isFailure shouldBe true
    result.exceptionOrNull()?.message?.contains("missing 'cases'") shouldBe true
  }

  test("throws when a fixture's version property is not a primitive") {
    val entries = mapOf("syntax/parsing.json" to """{"version":{"nested":"value"},"cases":[]}""")

    val result = runCatching { ConformanceManifestBuilder.build(entries, suiteVersion = "0.2.0") }

    result.isFailure shouldBe true
  }

  test("throws when a fixture's cases property is not an array") {
    val entries = mapOf("syntax/parsing.json" to """{"version":"0.1.0","cases":{"not":"an-array"}}""")

    val result = runCatching { ConformanceManifestBuilder.build(entries, suiteVersion = "0.2.0") }

    result.isFailure shouldBe true
  }
}
