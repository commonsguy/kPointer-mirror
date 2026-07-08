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

import com.commonsware.kpointer.conformance.ConformanceManifest
import com.commonsware.kpointer.conformance.ConformanceManifestBuilder
import com.commonsware.kpointer.conformance.ConformanceManifestValidator
import com.commonsware.kpointer.conformance.ManifestValidationResult
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.isDirectory
import kotlinx.serialization.json.Json

private const val MANIFEST_FILE_NAME = "manifest.json"

/**
 * Validates fixture discovery against any `manifest.json` present at the root of a scanned directory.
 *
 * A top-level directory input is only ever validated when it directly contains a `manifest.json` — this is the
 * concrete, local signal that the tree is a self-describing suite. Individual file inputs and directories without a
 * `manifest.json` are never validated, so an ad-hoc run against arbitrary fixtures is never affected.
 */
internal object ConformanceManifestChecker {
  /**
   * @param inputs The user-supplied top-level paths for this run (files and/or directories).
   * @return The merged validation result across every in-scope manifest, or `null` if no input directory directly
   *   contains a `manifest.json`.
   */
  fun validate(inputs: List<Path>): ManifestValidationResult? {
    val scopes = inputs.filter { it.isDirectory() && Files.exists(it.resolve(MANIFEST_FILE_NAME)) }

    if (scopes.isEmpty()) return null

    val results = scopes.map { validateScope(it) }

    return ManifestValidationResult(
      missingFiles = results.flatMap { it.missingFiles }.sorted(),
      unexpectedFiles = results.flatMap { it.unexpectedFiles }.sorted(),
      countMismatches = results.flatMap { it.countMismatches }.sortedBy { it.path },
    )
  }

  private fun validateScope(root: Path): ManifestValidationResult {
    val manifest =
      Json.decodeFromString(ConformanceManifest.serializer(), Files.readString(root.resolve(MANIFEST_FILE_NAME)))

    val discoveredTexts =
      ConformancePathResolver.resolveJsonFiles(listOf(root)).associate { file ->
        root.relativize(file).toString().replace(File.separatorChar, '/') to Files.readString(file)
      }

    val discoveredCounts =
      ConformanceManifestBuilder.build(discoveredTexts, suiteVersion = manifest.suiteVersion).files.associate {
        it.path to it.caseCount
      }

    return ConformanceManifestValidator.validate(manifest, discoveredCounts)
  }
}
