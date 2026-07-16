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
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import java.io.File
import java.nio.file.Files

val GenerateManifestMainSuite by testSuite {
  test("wrong number of arguments throws IllegalArgumentException with a usage message") {
    val exception = shouldThrow<IllegalArgumentException> { main(arrayOf("only-one-arg")) }

    exception.message shouldContain "usage:"
  }

  test("generates a manifest file, excluding schema and manifest files and subdirectories") {
    val dir = Files.createTempDirectory("kpointer-test").toFile()
    val fixtureDir = File(dir, "syntax")

    fixtureDir.mkdirs()
    File(fixtureDir, "parsing.json").writeText("""{"version":"0.1.0","cases":[{},{}]}""")
    File(fixtureDir, "parsing.schema.json").writeText("""{"not-a-fixture":true}""")
    File(dir, "manifest.json").writeText("""{"not-a-fixture":true}""")
    File(dir, "README.md").writeText("not a fixture")
    File(dir, "empty-subdir").mkdirs()

    val output = File(dir, "output/manifest.json")

    main(arrayOf(dir.path, "1.2.3", output.path))

    output.exists() shouldBe true
    output.readText() shouldContain "\"suiteVersion\": \"1.2.3\""
    output.readText() shouldContain "\"path\": \"syntax/parsing.json\""
    output.readText() shouldContain "\"caseCount\": 2"
    dir.deleteRecursively()
  }

  test("excludes .example.json golden files, which do not have a version/cases shape") {
    val dir = Files.createTempDirectory("kpointer-test").toFile()

    File(dir, "parsing.json").writeText("""{"version":"0.1.0","cases":[{}]}""")
    File(dir, "full-report.example.json").writeText("""{"reportFormat":"1.0","tool":{"name":"kPointer"}}""")

    val output = File(dir, "output/manifest.json")

    main(arrayOf(dir.path, "1.2.3", output.path))

    output.exists() shouldBe true
    output.readText() shouldContain "\"path\": \"parsing.json\""
    output.readText() shouldNotContain "full-report.example.json"
    dir.deleteRecursively()
  }

  test("generates a manifest file at a bare relative filename with no parent directory") {
    val dir = Files.createTempDirectory("kpointer-test").toFile()

    File(dir, "fixture.json").writeText("""{"version":"0.1.0","cases":[]}""")

    val output = File("generated-manifest-test-output.json")

    try {
      main(arrayOf(dir.path, "1.2.3", output.name))

      output.exists() shouldBe true
    } finally {
      output.delete()
      dir.deleteRecursively()
    }
  }
}
