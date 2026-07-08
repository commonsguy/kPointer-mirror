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
import kotlinx.serialization.Serializable

/**
 * A generated, out-of-band integrity index of the conformance suite.
 *
 * Unlike the per-file `version` already carried by each fixture envelope, this manifest records the *inventory* of the
 * whole suite: which fixture files should exist and how many cases each should contain. A runner that discovers fewer
 * files than expected can detect the shortfall by comparing against this manifest — something no fixture file can do on
 * its own, since a file that was never opened cannot assert anything about itself.
 *
 * @property manifestFormat The version of this manifest's own JSON envelope shape.
 * @property suiteVersion The aggregate conformance suite version.
 * @property files Per-fixture-file entries, sorted by [ConformanceManifestEntry.path].
 */
@Serializable
@Poko
@Suppress("detekt:LibraryEntitiesShouldNotBePublic")
public class ConformanceManifest(
  public val manifestFormat: String,
  public val suiteVersion: String,
  public val files: List<ConformanceManifestEntry>,
)

/**
 * A single fixture file's entry within a [ConformanceManifest].
 *
 * @property path The fixture file's path, relative to the `conformance/` directory.
 * @property version The suite version string from the fixture file's own envelope.
 * @property caseCount The number of cases in the fixture file's `cases` array.
 */
@Serializable
@Poko
@Suppress("detekt:LibraryEntitiesShouldNotBePublic")
public class ConformanceManifestEntry(public val path: String, public val version: String, public val caseCount: Int)
