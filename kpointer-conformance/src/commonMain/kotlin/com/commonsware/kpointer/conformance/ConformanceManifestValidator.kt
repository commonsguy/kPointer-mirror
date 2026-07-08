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

/**
 * Compares a [ConformanceManifest] against a discovered set of fixture files.
 *
 * This is the integrity check at the heart of the manifest's purpose: a runner reports what it actually found, and this
 * validator determines whether that matches the manifest's recorded inventory exactly.
 */
public object ConformanceManifestValidator {
  /**
   * @param manifest The manifest to validate against.
   * @param discovered Case counts for fixture files actually found, keyed by path relative to the `conformance/`
   *   directory.
   * @return A [ManifestValidationResult] describing any missing, unexpected, or miscounted files.
   */
  public fun validate(manifest: ConformanceManifest, discovered: Map<String, Int>): ManifestValidationResult {
    val manifestEntries = manifest.files.associateBy { it.path }

    val missingFiles = manifestEntries.keys.filter { it !in discovered }.sorted()
    val unexpectedFiles = discovered.keys.filter { it !in manifestEntries }.sorted()
    val countMismatches =
      manifestEntries.values
        .filter { entry -> discovered[entry.path]?.let { it != entry.caseCount } == true }
        .map { entry ->
          ConformanceManifestMismatch(
            path = entry.path,
            expected = entry.caseCount,
            actual = discovered.getValue(entry.path),
          )
        }
        .sortedBy { it.path }

    return ManifestValidationResult(
      missingFiles = missingFiles,
      unexpectedFiles = unexpectedFiles,
      countMismatches = countMismatches,
    )
  }
}
