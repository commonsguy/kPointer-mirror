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

import com.github.ajalt.clikt.core.UsageError
import de.infix.testBalloon.framework.core.testSuite
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.writeText

val ConformancePathResolverSuite by testSuite {
  test("single JSON file is returned as-is") {
    val dir = Files.createTempDirectory("kpointer-test")
    val file = dir.resolve("fixture.json")

    file.writeText("{}")

    val result = ConformancePathResolver.resolveJsonFiles(listOf(file))

    result shouldContainExactly listOf(file)
    dir.toFile().deleteRecursively()
  }

  test("schema JSON files are excluded from directory walk") {
    val dir = Files.createTempDirectory("kpointer-test")
    val fixture = dir.resolve("fixture.json")
    val schema = dir.resolve("fixture.schema.json")

    fixture.writeText("""{"schema":"https://example.com/fixture.schema.json","version":"1.0.0","cases":[]}""")
    schema.writeText("""{"${'$'}schema":"https://json-schema.org/draft/2020-12/schema"}""")

    val result = ConformancePathResolver.resolveJsonFiles(listOf(dir))

    result shouldContainExactly listOf(fixture)
    dir.toFile().deleteRecursively()
  }

  test("manifest.json is excluded from directory walk") {
    val dir = Files.createTempDirectory("kpointer-test")
    val fixture = dir.resolve("fixture.json")
    val manifest = dir.resolve("manifest.json")

    fixture.writeText("""{"schema":"https://example.com/fixture.schema.json","version":"1.0.0","cases":[]}""")
    manifest.writeText("""{"manifestFormat":"1.0","suiteVersion":"1.0.0","files":[]}""")

    val result = ConformancePathResolver.resolveJsonFiles(listOf(dir))

    result shouldContainExactly listOf(fixture)
    dir.toFile().deleteRecursively()
  }

  test("non-JSON files and subdirectories are excluded from directory walk") {
    val dir = Files.createTempDirectory("kpointer-test")
    val fixture = dir.resolve("fixture.json")
    val nonJson = dir.resolve("readme.txt")
    val subdir = dir.resolve("subdir")

    fixture.writeText("""{"schema":"https://example.com/fixture.schema.json","version":"1.0.0","cases":[]}""")
    nonJson.writeText("notes")
    Files.createDirectory(subdir)

    val result = ConformancePathResolver.resolveJsonFiles(listOf(dir))

    result shouldContainExactly listOf(fixture)
    dir.toFile().deleteRecursively()
  }

  test("JSON files with no top-level 'schema' property (e.g. the full-report golden example) are excluded") {
    val dir = Files.createTempDirectory("kpointer-test")
    val fixture = dir.resolve("fixture.json")
    val goldenExample = dir.resolve("full-report.example.json")

    fixture.writeText("""{"schema":"https://example.com/fixture.schema.json","version":"1.0.0","cases":[]}""")
    goldenExample.writeText("""{"reportFormat":"1.0","tool":{"name":"kPointer","version":"dev"}}""")

    val result = ConformancePathResolver.resolveJsonFiles(listOf(dir))

    result shouldContainExactly listOf(fixture)
    dir.toFile().deleteRecursively()
  }

  test("non-existent path throws UsageError") {
    val path = Path.of("/nonexistent/kpointer-test/fixture.json")

    shouldThrow<UsageError> { ConformancePathResolver.resolveJsonFiles(listOf(path)) }
  }

  test("duplicate file paths are deduplicated") {
    val dir = Files.createTempDirectory("kpointer-test")
    val file = dir.resolve("fixture.json")

    file.writeText("{}")

    val result = ConformancePathResolver.resolveJsonFiles(listOf(file, file))

    result.size shouldBe 1
    dir.toFile().deleteRecursively()
  }

  test("directory and its contained file deduplicate when both given") {
    val dir = Files.createTempDirectory("kpointer-test")
    val file = dir.resolve("fixture.json")

    file.writeText("{}")

    val result = ConformancePathResolver.resolveJsonFiles(listOf(dir, file))

    result.size shouldBe 1
    dir.toFile().deleteRecursively()
  }
}
