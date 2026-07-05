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

import kotlinx.serialization.Serializable

/** Top-level JSON report emitted when `--full-report` is specified. */
@Serializable
internal data class ConformanceReport(
  val reportFormat: String,
  val tool: ReportTool,
  val summary: ReportSummary,
  val files: List<ReportFile>,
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
