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

import com.commonsware.kpointer.conformance.ManifestValidationResult
import kotlinx.serialization.Serializable

/** Top-level JSON report emitted when `--full-report` is specified. */
@Serializable
internal data class ConformanceReport(
  val reportFormat: String,
  val tool: ReportTool,
  val summary: ReportSummary,
  val files: List<ReportFile>,
  val manifest: ReportManifest,
)

/** Tool identification block within a [ConformanceReport]. */
@Serializable internal data class ReportTool(val name: String, val version: String)

/** Aggregate statistics block within a [ConformanceReport]. */
@Serializable
internal data class ReportSummary(val total: Int, val passed: Int, val failed: Int, val skipped: Int, val ok: Boolean)

/** Per-file result block within a [ConformanceReport]. */
@Serializable
internal data class ReportFile(val path: String, val schema: String, val version: String, val cases: List<ReportCase>)

/** Per-case result within a [ReportFile]. */
@Serializable
internal data class ReportCase(
  val name: String,
  val status: String,
  val expected: String? = null,
  val actual: String? = null,
)

/**
 * Manifest validation outcome block within a [ConformanceReport].
 *
 * `validated` is `false`, with every other property `null`, when no in-scope directory input directly contained a
 * `manifest.json`.
 */
@Serializable
internal data class ReportManifest(
  val validated: Boolean,
  val ok: Boolean? = null,
  val missingFiles: List<String>? = null,
  val unexpectedFiles: List<String>? = null,
  val countMismatches: List<ReportManifestMismatch>? = null,
)

/** A single case-count mismatch within a [ReportManifest]. */
@Serializable internal data class ReportManifestMismatch(val path: String, val expected: Int, val actual: Int)

/** Converts a manifest validation outcome into its [ReportManifest] JSON representation. */
internal fun ManifestValidationResult?.toReportManifest(): ReportManifest =
  if (this == null) {
    ReportManifest(validated = false)
  } else {
    ReportManifest(
      validated = true,
      ok = ok,
      missingFiles = missingFiles,
      unexpectedFiles = unexpectedFiles,
      countMismatches = countMismatches.map { ReportManifestMismatch(it.path, it.expected, it.actual) },
    )
  }
