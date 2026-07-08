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
import io.kotest.matchers.string.shouldContain
import java.nio.file.Files
import kotlin.io.path.readText
import kotlin.io.path.writeText

private val PASSING_FIXTURE_JSON =
  """
  {
    "schema": "https://kpointer.commonsware.com/conformance/syntax/parsing.schema.json",
    "version": "0.1.0",
    "cases": [
      {
        "name": "root-pointer",
        "input": "",
        "encoding": "rfc6901",
        "expect": {
          "type": "success",
          "rfc6901": "",
          "fragment": "#",
          "dotNotation": ".",
          "depth": 0,
          "isRoot": true
        }
      }
    ]
  }
  """
    .trimIndent()

private val DOT_NOTATION_FIXTURE_JSON =
  """
  {
    "schema": "https://kpointer.commonsware.com/conformance/syntax/parsing.schema.json",
    "version": "0.1.0",
    "cases": [
      {
        "name": "root-from-dot-notation",
        "requiresCapability": "dotNotation",
        "input": ".",
        "encoding": "dotNotation",
        "expect": {
          "type": "success",
          "rfc6901": "",
          "fragment": "#",
          "dotNotation": ".",
          "depth": 0,
          "isRoot": true
        }
      }
    ]
  }
  """
    .trimIndent()

private val FAILING_WITH_SKIP_FIXTURE_JSON =
  """
  {
    "schema": "https://kpointer.commonsware.com/conformance/syntax/parsing.schema.json",
    "version": "0.1.0",
    "cases": [
      {
        "name": "wrong-rfc6901",
        "input": "/foo",
        "encoding": "rfc6901",
        "expect": {
          "type": "success",
          "rfc6901": "/bar",
          "fragment": "#/foo",
          "dotNotation": "foo",
          "depth": 1,
          "isRoot": false
        }
      },
      {
        "name": "root-from-dot-notation",
        "requiresCapability": "dotNotation",
        "input": ".",
        "encoding": "dotNotation",
        "expect": {
          "type": "success",
          "rfc6901": "",
          "fragment": "#",
          "dotNotation": ".",
          "depth": 0,
          "isRoot": true
        }
      }
    ]
  }
  """
    .trimIndent()

private val FAILING_FIXTURE_JSON =
  """
  {
    "schema": "https://kpointer.commonsware.com/conformance/syntax/parsing.schema.json",
    "version": "0.1.0",
    "cases": [
      {
        "name": "wrong-rfc6901",
        "input": "/foo",
        "encoding": "rfc6901",
        "expect": {
          "type": "success",
          "rfc6901": "/bar",
          "fragment": "#/foo",
          "dotNotation": "foo",
          "depth": 1,
          "isRoot": false
        }
      }
    ]
  }
  """
    .trimIndent()

val ConformanceCommandSuite by testSuite {
  test("all tests pass prints summary to stdout and exits 0") {
    val dir = Files.createTempDirectory("kpointer-test")
    val file = dir.resolve("fixture.json")

    file.writeText(PASSING_FIXTURE_JSON)

    val result = KPointerCommand().test(listOf("conformance", file.toString()))

    result.statusCode shouldBe 0
    result.stdout shouldContain "1/1 tests passed."
    dir.toFile().deleteRecursively()
  }

  test("failing test prints details to stderr and exits 1") {
    val dir = Files.createTempDirectory("kpointer-test")
    val file = dir.resolve("fixture.json")

    file.writeText(FAILING_FIXTURE_JSON)

    val result = KPointerCommand().test(listOf("conformance", file.toString()))

    result.statusCode shouldBe 1
    result.stderr shouldContain "FAILED: wrong-rfc6901"
    dir.toFile().deleteRecursively()
  }

  test("full-report without path writes JSON to stdout") {
    val dir = Files.createTempDirectory("kpointer-test")
    val file = dir.resolve("fixture.json")

    file.writeText(PASSING_FIXTURE_JSON)

    val result = KPointerCommand().test(listOf("conformance", "--full-report", file.toString()))

    result.statusCode shouldBe 0
    result.stdout shouldContain "\"reportFormat\""
    result.stdout shouldContain "\"1.0\""
    dir.toFile().deleteRecursively()
  }

  test("full-report with path writes JSON to file") {
    val dir = Files.createTempDirectory("kpointer-test")
    val fixture = dir.resolve("fixture.json")
    val report = dir.resolve("report.json")

    fixture.writeText(PASSING_FIXTURE_JSON)

    val result = KPointerCommand().test(listOf("conformance", "--full-report=${report}", fixture.toString()))

    result.statusCode shouldBe 0
    report.readText() shouldContain "\"reportFormat\""
    dir.toFile().deleteRecursively()
  }

  test("no path argument fails with error when default conformance dir is absent") {
    val result = KPointerCommand().test(listOf("conformance"))

    result.statusCode shouldBe 1
  }

  test("--no-dot-notation skips dot-notation cases and exits 0") {
    val dir = Files.createTempDirectory("kpointer-test")
    val file = dir.resolve("fixture.json")

    file.writeText(DOT_NOTATION_FIXTURE_JSON)

    val result = KPointerCommand().test(listOf("conformance", "--no-dot-notation", file.toString()))

    result.statusCode shouldBe 0
    result.stdout shouldContain "skipped"
    dir.toFile().deleteRecursively()
  }

  test("--no-dot-notation skipped count appears in full-report summary") {
    val dir = Files.createTempDirectory("kpointer-test")
    val file = dir.resolve("fixture.json")

    file.writeText(DOT_NOTATION_FIXTURE_JSON)

    val result = KPointerCommand().test(listOf("conformance", "--no-dot-notation", "--full-report", file.toString()))

    result.statusCode shouldBe 0
    result.stdout shouldContain "\"skipped\": 1"
    dir.toFile().deleteRecursively()
  }

  test("failing run with --no-dot-notation shows skipped count in error summary") {
    val dir = Files.createTempDirectory("kpointer-test")
    val file = dir.resolve("fixture.json")

    file.writeText(FAILING_WITH_SKIP_FIXTURE_JSON)

    val result = KPointerCommand().test(listOf("conformance", "--no-dot-notation", file.toString()))

    result.statusCode shouldBe 1
    result.stderr shouldContain "skipped"
    dir.toFile().deleteRecursively()
  }

  test("manifest-backed directory with matching fixtures validates and passes silently") {
    val dir = Files.createTempDirectory("kpointer-test")
    val fixture = dir.resolve("fixture.json")
    val manifest = dir.resolve("manifest.json")

    fixture.writeText(PASSING_FIXTURE_JSON)
    manifest.writeText(
      """
      {
        "manifestFormat": "1.0",
        "suiteVersion": "0.1.0",
        "files": [
          { "path": "fixture.json", "version": "0.1.0", "caseCount": 1 }
        ]
      }
      """
        .trimIndent()
    )

    val result = KPointerCommand().test(listOf("conformance", dir.toString()))

    result.statusCode shouldBe 0
    result.stdout shouldContain "1/1 tests passed."
    result.stderr shouldBe ""
    dir.toFile().deleteRecursively()
  }

  test("manifest mismatch from a deleted fixture exits 4 and reports the missing file") {
    val dir = Files.createTempDirectory("kpointer-test")
    val fixture1 = dir.resolve("fixture1.json")
    val manifest = dir.resolve("manifest.json")

    fixture1.writeText(PASSING_FIXTURE_JSON)
    manifest.writeText(
      """
      {
        "manifestFormat": "1.0",
        "suiteVersion": "0.1.0",
        "files": [
          { "path": "fixture1.json", "version": "0.1.0", "caseCount": 1 },
          { "path": "fixture2.json", "version": "0.1.0", "caseCount": 1 }
        ]
      }
      """
        .trimIndent()
    )

    val result = KPointerCommand().test(listOf("conformance", dir.toString()))

    result.statusCode shouldBe 4
    result.stderr shouldContain "MANIFEST MISMATCH"
    result.stderr shouldContain "missing:    fixture2.json"
    dir.toFile().deleteRecursively()
  }

  test("manifest mismatch from a wrong case count exits 4 and reports the count mismatch") {
    val dir = Files.createTempDirectory("kpointer-test")
    val fixture = dir.resolve("fixture.json")
    val manifest = dir.resolve("manifest.json")

    fixture.writeText(PASSING_FIXTURE_JSON)
    manifest.writeText(
      """
      {
        "manifestFormat": "1.0",
        "suiteVersion": "0.1.0",
        "files": [
          { "path": "fixture.json", "version": "0.1.0", "caseCount": 2 }
        ]
      }
      """
        .trimIndent()
    )

    val result = KPointerCommand().test(listOf("conformance", dir.toString()))

    result.statusCode shouldBe 4
    result.stderr shouldContain "MANIFEST MISMATCH"
    result.stderr shouldContain "count mismatch: fixture.json (expected 2, actual 1)"
    dir.toFile().deleteRecursively()
  }

  test("single-file run skips manifest validation even when a mismatched manifest.json is a sibling") {
    val dir = Files.createTempDirectory("kpointer-test")
    val fixture = dir.resolve("fixture.json")
    val manifest = dir.resolve("manifest.json")

    fixture.writeText(PASSING_FIXTURE_JSON)
    manifest.writeText(
      """
      {
        "manifestFormat": "1.0",
        "suiteVersion": "0.1.0",
        "files": [
          { "path": "fixture.json", "version": "0.1.0", "caseCount": 2 }
        ]
      }
      """
        .trimIndent()
    )

    val result = KPointerCommand().test(listOf("conformance", fixture.toString()))

    result.statusCode shouldBe 0
    result.stderr shouldBe ""
    dir.toFile().deleteRecursively()
  }

  test("manifest-less directory skips validation without error") {
    val dir = Files.createTempDirectory("kpointer-test")
    val fixture = dir.resolve("fixture.json")

    fixture.writeText(PASSING_FIXTURE_JSON)

    val result = KPointerCommand().test(listOf("conformance", dir.toString()))

    result.statusCode shouldBe 0
    result.stderr shouldBe ""
    dir.toFile().deleteRecursively()
  }

  test("full-report with a matching manifest reports validated and ok") {
    val dir = Files.createTempDirectory("kpointer-test")
    val fixture = dir.resolve("fixture.json")
    val manifest = dir.resolve("manifest.json")

    fixture.writeText(PASSING_FIXTURE_JSON)
    manifest.writeText(
      """
      {
        "manifestFormat": "1.0",
        "suiteVersion": "0.1.0",
        "files": [
          { "path": "fixture.json", "version": "0.1.0", "caseCount": 1 }
        ]
      }
      """
        .trimIndent()
    )

    val result = KPointerCommand().test(listOf("conformance", "--full-report", dir.toString()))

    result.statusCode shouldBe 0
    result.stdout shouldContain "\"validated\": true"
    result.stdout shouldContain "\"ok\": true"
    dir.toFile().deleteRecursively()
  }

  test("full-report with a mismatched manifest reports validated, not ok, and exits 4") {
    val dir = Files.createTempDirectory("kpointer-test")
    val fixture = dir.resolve("fixture.json")
    val manifest = dir.resolve("manifest.json")

    fixture.writeText(PASSING_FIXTURE_JSON)
    manifest.writeText(
      """
      {
        "manifestFormat": "1.0",
        "suiteVersion": "0.1.0",
        "files": [
          { "path": "fixture.json", "version": "0.1.0", "caseCount": 2 }
        ]
      }
      """
        .trimIndent()
    )

    val result = KPointerCommand().test(listOf("conformance", "--full-report", dir.toString()))

    result.statusCode shouldBe 4
    result.stdout shouldContain "\"validated\": true"
    result.stdout shouldContain "\"countMismatches\""
    dir.toFile().deleteRecursively()
  }
}
