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

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * A single syntax-layer parsing conformance fixture, decoded from `conformance/syntax/parsing.json`.
 *
 * @property name Unique fixture identifier.
 * @property description Optional human-readable description.
 * @property requiresCapability If non-null, the name of the capability a runner must declare to be accountable for this
 *   case; `null` means the case is mandatory for all runners.
 * @property input The pointer string to parse.
 * @property encoding The encoding used to interpret [input].
 * @property expect The expected outcome of parsing [input].
 */
@Serializable
internal class SyntaxParseFixture(
  val name: String,
  val description: String? = null,
  val requiresCapability: String? = null,
  val input: String,
  val encoding: SyntaxEncoding,
  val expect: SyntaxParseExpect,
)

/** The encoding used to parse a pointer string in a [SyntaxParseFixture]. */
@Serializable
internal enum class SyntaxEncoding {
  /** Strict RFC 6901 format: empty string or a string starting with `/`. */
  @SerialName("rfc6901") RFC6901,

  /** URI fragment format: a string starting with `#`, percent-encoded per RFC 6901 §6. */
  @SerialName("fragment") FRAGMENT,

  /** Mustache-style dot-notation format: segments separated by `.`. */
  @SerialName("dotNotation") DOT_NOTATION,

  /** Auto-dispatch: delegates to RFC 6901, fragment, or dot notation based on the prefix. */
  @SerialName("auto") AUTO,
}

/** The expected outcome of parsing a pointer string in a [SyntaxParseFixture]. */
@Serializable
internal sealed interface SyntaxParseExpect {
  /**
   * Parsing succeeded and the pointer has the described properties.
   *
   * @property rfc6901 The expected result of [com.commonsware.kpointer.KPointer.toString].
   * @property fragment The expected result of [com.commonsware.kpointer.KPointer.toFragment].
   * @property dotNotation The expected result of [com.commonsware.kpointer.KPointer.toDotNotation], or `null` to skip
   *   this check.
   * @property depth The expected [com.commonsware.kpointer.KPointer.depth].
   * @property isRoot The expected [com.commonsware.kpointer.KPointer.isRoot].
   */
  @Serializable
  @SerialName("success")
  class Success(
    val rfc6901: String,
    val fragment: String,
    val dotNotation: String? = null,
    val depth: Int,
    val isRoot: Boolean,
  ) : SyntaxParseExpect

  /**
   * Parsing is expected to fail.
   *
   * @property errorCode The canonical `errorCode` (e.g. `"KP-1001"`) the failure must match, or `null` to accept any
   *   failure.
   */
  @Serializable @SerialName("error") class Error(val errorCode: String? = null) : SyntaxParseExpect
}

/**
 * A single conformance fixture for the relative-pointer compute operation (`KPointer.minus(KPointer)`), decoded from
 * `conformance/syntax/relative-compute.json`.
 *
 * @property name Unique fixture identifier.
 * @property description Optional human-readable description.
 * @property requiresCapability If non-null, the name of the capability a runner must declare to be accountable for this
 *   case; `null` means the case is mandatory for all runners.
 * @property from The RFC 6901 string of the starting pointer.
 * @property to The RFC 6901 string of the target pointer.
 * @property expectedRelative The expected relative JSON pointer string produced by `from - to`.
 */
@Serializable
internal class RelativeComputeFixture(
  val name: String,
  val description: String? = null,
  val requiresCapability: String? = null,
  val from: String,
  val to: String,
  val expectedRelative: String,
)

/**
 * A single conformance fixture for the relative-pointer apply operation (`KPointer.plus(String)`), decoded from
 * `conformance/syntax/relative-apply.json`.
 *
 * @property name Unique fixture identifier.
 * @property description Optional human-readable description.
 * @property requiresCapability If non-null, the name of the capability a runner must declare to be accountable for this
 *   case; `null` means the case is mandatory for all runners.
 * @property base The RFC 6901 base pointer string.
 * @property relative The relative JSON pointer string to apply.
 * @property expect The expected [RelativeApplyResult].
 */
@Serializable
internal class RelativeApplyFixture(
  val name: String,
  val description: String? = null,
  val requiresCapability: String? = null,
  val base: String,
  val relative: String,
  val expect: RelativeApplyResult,
)

/** The expected outcome of applying a relative JSON pointer. */
@Serializable
internal sealed interface RelativeApplyResult {
  /**
   * The result is an absolute pointer.
   *
   * @property rfc6901 The expected RFC 6901 string of the resolved [com.commonsware.kpointer.KPointer].
   */
  @Serializable @SerialName("pointer") class Pointer(val rfc6901: String) : RelativeApplyResult

  /**
   * The result is an array index (relative pointer ended with `#` at an integer segment).
   *
   * @property index The expected zero-based array index.
   */
  @Serializable @SerialName("index") class Index(val index: Int) : RelativeApplyResult

  /**
   * The result is an object member key (relative pointer ended with `#` at a non-integer segment).
   *
   * @property key The expected member key string.
   */
  @Serializable @SerialName("key") class Key(val key: String) : RelativeApplyResult

  /**
   * Applying the relative pointer is expected to fail.
   *
   * @property errorCode The canonical `errorCode` (e.g. `"KP-2001"`) the failure must match, or `null` to accept any
   *   failure.
   */
  @Serializable @SerialName("error") class Error(val errorCode: String? = null) : RelativeApplyResult
}
