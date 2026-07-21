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
import kotlin.io.path.writeText

val ResolveCommandSuite by testSuite {
  // outcome: resolved

  test("resolved: JSON struct value is written to stdout and exits 0") {
    val dir = Files.createTempDirectory("kpointer-resolve-test")
    val file = dir.resolve("doc.json")

    file.writeText("""{"a":"hello"}""")

    val result = KPointerCommand().test(listOf("resolve", "/a", "--document", file.toString()))

    result.statusCode shouldBe 0
    result.stdout.trim() shouldBe "hello"
    dir.toFile().deleteRecursively()
  }

  test("resolved: root pointer returns compact JSON of full document") {
    val dir = Files.createTempDirectory("kpointer-resolve-test")
    val file = dir.resolve("doc.json")

    file.writeText("""{"a":"hello"}""")

    val result = KPointerCommand().test(listOf("resolve", "", "--document", file.toString()))

    result.statusCode shouldBe 0
    result.stdout.trim() shouldBe """{"a":"hello"}"""
    dir.toFile().deleteRecursively()
  }

  test("resolved: YAML format inferred from file extension") {
    val dir = Files.createTempDirectory("kpointer-resolve-test")
    val file = dir.resolve("doc.yaml")

    file.writeText("a: hello")

    val result = KPointerCommand().test(listOf("resolve", "/a", "--document", file.toString()))

    result.statusCode shouldBe 0
    result.stdout.trim() shouldBe "hello"
    dir.toFile().deleteRecursively()
  }

  test("resolved: unrecognized file extension falls back to JSON") {
    val dir = Files.createTempDirectory("kpointer-resolve-test")
    val file = dir.resolve("doc.xyz")

    file.writeText("""{"a":"hello"}""")

    val result = KPointerCommand().test(listOf("resolve", "/a", "--document", file.toString()))

    result.statusCode shouldBe 0
    result.stdout.trim() shouldBe "hello"
    dir.toFile().deleteRecursively()
  }

  test("resolved: file with no extension falls back to JSON") {
    val dir = Files.createTempDirectory("kpointer-resolve-test")
    val file = dir.resolve("docnoext")

    file.writeText("""{"a":"hello"}""")

    val result = KPointerCommand().test(listOf("resolve", "/a", "--document", file.toString()))

    result.statusCode shouldBe 0
    result.stdout.trim() shouldBe "hello"
    dir.toFile().deleteRecursively()
  }

  test("resolved: explicit --format option overrides file extension") {
    val dir = Files.createTempDirectory("kpointer-resolve-test")
    val file = dir.resolve("doc.txt")

    file.writeText("a: hello")

    val result = KPointerCommand().test(listOf("resolve", "/a", "--document", file.toString(), "--format", "yaml"))

    result.statusCode shouldBe 0
    result.stdout.trim() shouldBe "hello"
    dir.toFile().deleteRecursively()
  }

  test("resolved: JSON array document resolves element by index") {
    val dir = Files.createTempDirectory("kpointer-resolve-test")
    val file = dir.resolve("doc.json")

    file.writeText("""["alpha","beta","gamma"]""")

    val result = KPointerCommand().test(listOf("resolve", "/1", "--document", file.toString()))

    result.statusCode shouldBe 0
    result.stdout.trim() shouldBe "beta"
    dir.toFile().deleteRecursively()
  }

  // outcome: absent

  test("absent: missing key writes (absent) to stdout and exits 0") {
    val dir = Files.createTempDirectory("kpointer-resolve-test")
    val file = dir.resolve("doc.json")

    file.writeText("""{"a":"hello"}""")

    val result = KPointerCommand().test(listOf("resolve", "/missing", "--document", file.toString()))

    result.statusCode shouldBe 0
    result.stdout.trim() shouldBe "(absent)"
    dir.toFile().deleteRecursively()
  }

  // outcome: error (KPointerException)

  test("error: malformed JavaScript access path pointer writes KP error code to stderr and exits 2") {
    val dir = Files.createTempDirectory("kpointer-resolve-test")
    val file = dir.resolve("doc.json")

    file.writeText("""{"a":"hello"}""")

    val result = KPointerCommand().test(listOf("resolve", "foo[0", "--document", file.toString()))

    result.statusCode shouldBe 2
    result.stderr shouldContain "KP-1004"
    dir.toFile().deleteRecursively()
  }

  // outcome: error (KpaAccessError)

  test("error: resolve through primitive writes KP error code to stderr and exits 2") {
    val dir = Files.createTempDirectory("kpointer-resolve-test")
    val file = dir.resolve("doc.json")

    file.writeText("""{"a":"hello"}""")

    val result = KPointerCommand().test(listOf("resolve", "/a/nested", "--document", file.toString()))

    result.statusCode shouldBe 2
    result.stderr shouldContain "KP-3001"
    dir.toFile().deleteRecursively()
  }

  // outcome: invalid-input

  test("invalid-input: JSON primitive root writes message to stderr and exits 3") {
    val dir = Files.createTempDirectory("kpointer-resolve-test")
    val file = dir.resolve("doc.json")

    file.writeText("42")

    val result = KPointerCommand().test(listOf("resolve", "/a", "--document", file.toString()))

    result.statusCode shouldBe 3
    result.stderr.isNotEmpty() shouldBe true
    dir.toFile().deleteRecursively()
  }

  // outcome: crash

  test("crash: malformed JSON document writes stack trace to stderr and exits 3") {
    val dir = Files.createTempDirectory("kpointer-resolve-test")
    val file = dir.resolve("doc.json")

    file.writeText("{invalid json")

    val result = KPointerCommand().test(listOf("resolve", "/a", "--document", file.toString()))

    result.statusCode shouldBe 3
    result.stderr.isNotEmpty() shouldBe true
    dir.toFile().deleteRecursively()
  }

  // outcome: error (KpaAccessError) --json mode

  test("--json error: KpaAccessError emits outcome envelope to stdout and exits 2") {
    val dir = Files.createTempDirectory("kpointer-resolve-test")
    val file = dir.resolve("doc.json")

    file.writeText("""{"a":"hello"}""")

    val result = KPointerCommand().test(listOf("resolve", "--json", "/a/nested", "--document", file.toString()))

    result.statusCode shouldBe 2
    result.stdout shouldContain """"outcome":"error""""
    result.stdout shouldContain """"errorCode":"KP-3001""""
    dir.toFile().deleteRecursively()
  }

  // --json mode: one envelope per outcome

  test("--json resolved: emits outcome envelope to stdout and exits 0") {
    val dir = Files.createTempDirectory("kpointer-resolve-test")
    val file = dir.resolve("doc.json")

    file.writeText("""{"a":"hello"}""")

    val result = KPointerCommand().test(listOf("resolve", "--json", "/a", "--document", file.toString()))

    result.statusCode shouldBe 0
    result.stdout.trim() shouldBe """{"outcome":"resolved","value":{"kind":"string","value":"hello"}}"""
    dir.toFile().deleteRecursively()
  }

  test("--json absent: emits outcome envelope to stdout and exits 0") {
    val dir = Files.createTempDirectory("kpointer-resolve-test")
    val file = dir.resolve("doc.json")

    file.writeText("""{"a":"hello"}""")

    val result = KPointerCommand().test(listOf("resolve", "--json", "/missing", "--document", file.toString()))

    result.statusCode shouldBe 0
    result.stdout.trim() shouldBe """{"outcome":"absent"}"""
    dir.toFile().deleteRecursively()
  }

  test("--json error: emits outcome envelope to stdout and exits 2") {
    val dir = Files.createTempDirectory("kpointer-resolve-test")
    val file = dir.resolve("doc.json")

    file.writeText("""{"a":"hello"}""")

    val result = KPointerCommand().test(listOf("resolve", "--json", "foo[0", "--document", file.toString()))

    result.statusCode shouldBe 2
    result.stdout shouldContain """"outcome":"error""""
    result.stdout shouldContain """"errorCode":"KP-1004""""
    dir.toFile().deleteRecursively()
  }

  test("--json invalid-input: emits outcome envelope to stdout and exits 3") {
    val dir = Files.createTempDirectory("kpointer-resolve-test")
    val file = dir.resolve("doc.json")

    file.writeText("42")

    val result = KPointerCommand().test(listOf("resolve", "--json", "/a", "--document", file.toString()))

    result.statusCode shouldBe 3
    result.stdout shouldContain """"outcome":"invalid-input""""
    result.stdout shouldContain """"message":"""
    dir.toFile().deleteRecursively()
  }

  test("--json crash: emits outcome envelope to stdout and exits 3") {
    val dir = Files.createTempDirectory("kpointer-resolve-test")
    val file = dir.resolve("doc.json")

    file.writeText("{invalid json")

    val result = KPointerCommand().test(listOf("resolve", "--json", "/a", "--document", file.toString()))

    result.statusCode shouldBe 3
    result.stdout shouldContain """"outcome":"crash""""
    result.stdout shouldContain """"exception":"""
    dir.toFile().deleteRecursively()
  }

  test("--json resolved: JSON and YAML inputs yield identical value model") {
    val dir = Files.createTempDirectory("kpointer-resolve-test")
    val jsonFile = dir.resolve("doc.json")
    val yamlFile = dir.resolve("doc.yaml")

    jsonFile.writeText("""{"a":"hello"}""")
    yamlFile.writeText("a: hello")

    val jsonResult = KPointerCommand().test(listOf("resolve", "--json", "/a", "--document", jsonFile.toString()))
    val yamlResult = KPointerCommand().test(listOf("resolve", "--json", "/a", "--document", yamlFile.toString()))

    jsonResult.statusCode shouldBe 0
    yamlResult.statusCode shouldBe 0
    jsonResult.stdout.trim() shouldBe yamlResult.stdout.trim()
    dir.toFile().deleteRecursively()
  }
}
