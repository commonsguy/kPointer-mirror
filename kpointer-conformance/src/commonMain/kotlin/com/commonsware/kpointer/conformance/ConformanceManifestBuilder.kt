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

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

private const val MANIFEST_FORMAT = "1.0"

/**
 * Builds a [ConformanceManifest] from fixture file texts.
 *
 * Pure and filesystem-free: the caller supplies fixture texts keyed by their path relative to the `conformance/`
 * directory, so this object stays multiplatform and unit-testable without touching the file system. Case counts are
 * derived structurally from the length of each fixture's `cases` array, without running any case, so generation does
 * not depend on a passing suite.
 */
public object ConformanceManifestBuilder {
  /**
   * @param entries Fixture file texts, keyed by path relative to the `conformance/` directory.
   * @param suiteVersion The aggregate conformance suite version to record in the manifest.
   * @return A [ConformanceManifest] with [ConformanceManifest.files] sorted by path.
   * @throws IllegalStateException if any fixture text is missing a `version` or `cases` property.
   */
  public fun build(entries: Map<String, String>, suiteVersion: String): ConformanceManifest {
    val files =
      entries
        .map { (path, text) ->
          val envelope = Json.parseToJsonElement(text).jsonObject
          val versionElement = envelope["version"] ?: error("fixture JSON missing 'version' property")
          val casesElement = envelope["cases"] ?: error("fixture JSON missing 'cases' property")
          val version = versionElement.jsonPrimitive.content
          val caseCount = casesElement.jsonArray.size

          ConformanceManifestEntry(path = path, version = version, caseCount = caseCount)
        }
        .sortedBy { it.path }

    return ConformanceManifest(manifestFormat = MANIFEST_FORMAT, suiteVersion = suiteVersion, files = files)
  }
}
