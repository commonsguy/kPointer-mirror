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

private val SAMPLE_MANIFEST =
  ConformanceManifest(
    manifestFormat = "1.0",
    suiteVersion = "0.2.0",
    files =
      listOf(
        ConformanceManifestEntry(path = "algorithm/mutate.json", version = "0.1.0", caseCount = 17),
        ConformanceManifestEntry(path = "syntax/parsing.json", version = "0.1.0", caseCount = 22),
      ),
  )

val ConformanceManifestValidatorSuite by testSuite {
  test("returns an ok result when discovered files match the manifest exactly") {
    val discovered = mapOf("algorithm/mutate.json" to 17, "syntax/parsing.json" to 22)

    val result = ConformanceManifestValidator.validate(SAMPLE_MANIFEST, discovered)

    result.ok shouldBe true
    result.missingFiles shouldBe emptyList()
    result.unexpectedFiles shouldBe emptyList()
    result.countMismatches shouldBe emptyList()
  }

  test("reports a missing file that is in the manifest but was not discovered") {
    val discovered = mapOf("algorithm/mutate.json" to 17)

    val result = ConformanceManifestValidator.validate(SAMPLE_MANIFEST, discovered)

    result.ok shouldBe false
    result.missingFiles shouldBe listOf("syntax/parsing.json")
    result.unexpectedFiles shouldBe emptyList()
    result.countMismatches shouldBe emptyList()
  }

  test("reports an unexpected file that was discovered but is not in the manifest") {
    val discovered =
      mapOf("algorithm/mutate.json" to 17, "syntax/parsing.json" to 22, "syntax/relative-apply.json" to 9)

    val result = ConformanceManifestValidator.validate(SAMPLE_MANIFEST, discovered)

    result.ok shouldBe false
    result.missingFiles shouldBe emptyList()
    result.unexpectedFiles shouldBe listOf("syntax/relative-apply.json")
    result.countMismatches shouldBe emptyList()
  }

  test("reports a count mismatch when a discovered file's case count differs") {
    val discovered = mapOf("algorithm/mutate.json" to 17, "syntax/parsing.json" to 20)

    val result = ConformanceManifestValidator.validate(SAMPLE_MANIFEST, discovered)

    result.ok shouldBe false
    result.missingFiles shouldBe emptyList()
    result.unexpectedFiles shouldBe emptyList()
    result.countMismatches shouldBe
      listOf(ConformanceManifestMismatch(path = "syntax/parsing.json", expected = 22, actual = 20))
  }
}
