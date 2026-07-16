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

import java.io.File
import kotlinx.serialization.json.Json

private val MANIFEST_JSON = Json { prettyPrint = true }
private const val EXPECTED_ARG_COUNT = 3

/**
 * Generates a conformance suite manifest from the fixture files under a `conformance/` directory tree.
 *
 * Invoked by the `generateConformanceManifest` and `checkConformanceManifest` Gradle tasks against this module's jvm
 * runtime classpath, so the counting logic in [ConformanceManifestBuilder] is not reimplemented in the build script.
 *
 * @param args Three positional arguments, in order: the path to the `conformance/` directory to scan, the suite version
 *   to record in the manifest, and the file path to write the generated manifest to.
 */
@Suppress("detekt:LibraryEntitiesShouldNotBePublic")
public fun main(args: Array<String>) {
  require(args.size == EXPECTED_ARG_COUNT) { "usage: <conformance-dir> <suite-version> <output-file>" }

  val conformanceDir = File(args[0])
  val suiteVersion = args[1]
  val outputFile = File(args[2])

  val entries =
    conformanceDir
      .walkTopDown()
      .filter {
        it.isFile &&
          it.extension == "json" &&
          !it.name.endsWith(".schema.json") &&
          !it.name.endsWith(".example.json") &&
          it.name != "manifest.json"
      }
      .associate { file -> file.relativeTo(conformanceDir).path.replace(File.separatorChar, '/') to file.readText() }

  val manifest = ConformanceManifestBuilder.build(entries, suiteVersion)

  outputFile.parentFile?.mkdirs()
  outputFile.writeText(MANIFEST_JSON.encodeToString(ConformanceManifest.serializer(), manifest) + "\n")
}
