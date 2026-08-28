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
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.extension
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

/**
 * Resolves a list of user-supplied filesystem paths into a flat, de-duplicated list of `.json` files. Files are kept
 * as-is; directories are walked recursively and every regular file with the `.json` extension whose top-level object
 * carries a `"schema"` property is collected. This naturally excludes `*.schema.json` files (which carry `"$schema"`,
 * not `"schema"`), `manifest.json`, and non-fixture reference documents such as `full-report.example.json` — none of
 * which is itself a dispatchable conformance fixture.
 */
internal object ConformancePathResolver {
  /**
   * @param paths the user-supplied paths (files or directories).
   * @return the flattened `.json` file list, de-duplicated, source order preserved.
   * @throws UsageError if any path in [paths] does not exist.
   */
  fun resolveJsonFiles(paths: List<Path>): List<Path> {
    val accumulator = linkedSetOf<Path>()

    paths.forEach { path ->
      when {
        !Files.exists(path) -> throw UsageError("path does not exist: $path")
        path.isRegularFile() -> accumulator.add(path)
        path.isDirectory() -> walkJsonFiles(path, accumulator)
      }
    }

    return accumulator.toList()
  }

  private fun walkJsonFiles(dir: Path, accumulator: MutableSet<Path>) {
    Files.walk(dir).use { stream ->
      stream
        .filter { it.isRegularFile() && it.extension == "json" && it.hasSchemaProperty() }
        .sorted()
        .forEach { accumulator.add(it) }
    }
  }

  private fun Path.hasSchemaProperty(): Boolean = runCatching {
    Json.parseToJsonElement(Files.readString(this)).jsonObject.containsKey("schema")
  }
    .getOrDefault(false)
}
