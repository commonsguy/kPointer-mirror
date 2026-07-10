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

/**
 * Guards against `suiteVersion` (from the `conformanceSuite` catalog entry) drifting from any individual fixture file's
 * own `version` property — the two are required to be identical.
 */
val ConformanceSuiteVersionSuite by testSuite {
  test("every fixture file's version matches the suite version") {
    val entries =
      ConformanceFixtures.algorithm.mapKeys { (name, _) -> "algorithm/$name.json" } +
        ConformanceFixtures.syntax.mapKeys { (name, _) -> "syntax/$name.json" } +
        mapOf("error-codes.json" to ConformanceFixtures.errorCodes)

    val manifest = ConformanceManifestBuilder.build(entries, suiteVersion = ConformanceFixtures.suiteVersion)

    manifest.files.forEach { entry -> entry.version shouldBe manifest.suiteVersion }
  }
}
