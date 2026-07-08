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

import dev.drewhamilton.poko.Poko

/**
 * The outcome of validating a [ConformanceManifest] against a discovered set of fixture files.
 *
 * @property missingFiles Paths present in the manifest but not found among the discovered fixtures, sorted.
 * @property unexpectedFiles Paths discovered among the fixtures but not present in the manifest, sorted.
 * @property countMismatches Files present in both the manifest and the discovered set whose case count differs, sorted
 *   by path.
 */
@Poko
@Suppress("detekt:LibraryEntitiesShouldNotBePublic")
public class ManifestValidationResult(
  public val missingFiles: List<String>,
  public val unexpectedFiles: List<String>,
  public val countMismatches: List<ConformanceManifestMismatch>,
) {
  /** `true` when the manifest matches the discovered fixtures exactly: no missing, unexpected, or miscounted files. */
  public val ok: Boolean
    get() = missingFiles.isEmpty() && unexpectedFiles.isEmpty() && countMismatches.isEmpty()
}

/**
 * A single fixture file whose discovered case count differs from what the manifest recorded.
 *
 * @property path The fixture file's path, relative to the `conformance/` directory.
 * @property expected The case count recorded in the manifest.
 * @property actual The case count found in the discovered fixture file.
 */
@Poko
@Suppress("detekt:LibraryEntitiesShouldNotBePublic")
public class ConformanceManifestMismatch(public val path: String, public val expected: Int, public val actual: Int)
