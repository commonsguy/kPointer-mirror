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
}
