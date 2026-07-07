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

@file:OptIn(ExperimentalSerializationApi::class)

package com.commonsware.kpointer.cli

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import kotlinx.serialization.json.JsonElement

/**
 * Structured JSON envelope emitted in `--json` mode for every resolve outcome.
 *
 * The `outcome` field (the class discriminator) identifies which variant is present: `resolved`, `absent`, `error`,
 * `invalid-input`, or `crash`. In `--json` mode one object of this type is written to stdout for every invocation
 * regardless of whether the resolution succeeded or failed.
 */
@Serializable
@JsonClassDiscriminator("outcome")
internal sealed class ResolveReport {
  /**
   * The pointer identified a value.
   *
   * @property value The canonical `{ "kind", "value" }` model for the resolved element, as produced by
   *   [ResolvedRenderer.renderModel].
   */
  @Serializable @SerialName("resolved") internal data class Resolved(val value: JsonElement) : ResolveReport()

  /** The pointer is syntactically valid but the key or index was absent in the document. */
  @Serializable @SerialName("absent") internal data object Absent : ResolveReport()

  /**
   * A [com.commonsware.kpointer.KPointerException] or [com.commonsware.kpointer.adapter.KpaAccessError] was raised
   * during pointer parse or resolution.
   *
   * @property errorCode The canonical kPointer error code (e.g. `KP-1004`).
   * @property message The exception message.
   */
  @Serializable
  @SerialName("error")
  internal data class Error(val errorCode: String, val message: String) : ResolveReport()

  /**
   * The document root is a primitive rather than a struct or list, making resolution impossible.
   *
   * @property message A human-readable description of the problem.
   */
  @Serializable @SerialName("invalid-input") internal data class InvalidInput(val message: String) : ResolveReport()

  /**
   * An unexpected throwable was raised (e.g. malformed document, IO error).
   *
   * @property exception The simple class name of the throwable.
   * @property message The throwable's message, or an empty string if absent.
   */
  @Serializable
  @SerialName("crash")
  internal data class Crash(val exception: String, val message: String) : ResolveReport()
}
