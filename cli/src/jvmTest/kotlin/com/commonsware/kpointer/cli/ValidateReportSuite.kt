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
import io.kotest.matchers.string.shouldNotBeEmpty
import java.nio.file.Files
import java.nio.file.Path

private val VALID_REPORT_JSON =
  """
  {
    "reportFormat": "1.0",
    "tool": { "name": "kPointer", "version": "dev" },
    "summary": { "total": 0, "passed": 0, "failed": 0, "skipped": 0, "ok": true },
    "files": [],
    "manifest": { "validated": false }
  }
  """
    .trimIndent()

private val INVALID_REPORT_JSON =
  """
  {
    "reportFormat": "1.0",
    "tool": { "name": "kPointer", "version": "dev" },
    "files": [],
    "manifest": { "validated": false }
  }
  """
    .trimIndent()

val ValidateReportSuite by testSuite {
  test("a valid report is accepted") {
    val dir = Files.createTempDirectory("kpointer-test")
    val file = dir.resolve("report.json")

    file.toFile().writeText(VALID_REPORT_JSON)

    val result = KPointerCommand().test(listOf("validate-report", file.toString()))

    result.statusCode shouldBe 0
    dir.toFile().deleteRecursively()
  }

  test("a schema-violating report is rejected") {
    val dir = Files.createTempDirectory("kpointer-test")
    val file = dir.resolve("report.json")

    file.toFile().writeText(INVALID_REPORT_JSON)

    val result = KPointerCommand().test(listOf("validate-report", file.toString()))

    result.statusCode shouldBe 1
    result.stderr.shouldNotBeEmpty()
  }

  test("the golden full-report.example.json validates against the published schema") {
    val golden = Path.of("../conformance/full-report.example.json")

    val result = KPointerCommand().test(listOf("validate-report", golden.toString()))

    result.statusCode shouldBe 0
  }
}
