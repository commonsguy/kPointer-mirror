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

@file:Suppress("detekt:LibraryEntitiesShouldNotBePublic")

package com.commonsware.kpointer.conformance

import dev.drewhamilton.poko.Poko
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * A single conformance fixture for the relative-pointer apply operation (`KPointer.plus(String)`).
 *
 * The runner parses [base] as an RFC 6901 pointer, applies [relative] to it, and compares the [RelativeApplyResult]
 * with [expect].
 *
 * @param name Unique fixture identifier.
 * @param description Optional human-readable description.
 * @param base The RFC 6901 base pointer string.
 * @param relative The relative JSON pointer string to apply.
 * @param expect The expected [RelativeApplyResult].
 */
@Poko
@Serializable
public class RelativeApplyFixture(
  public val name: String,
  public val description: String? = null,
  public val base: String,
  public val relative: String,
  public val expect: RelativeApplyResult,
)

/** The expected outcome of applying a relative JSON pointer. */
@Serializable
public sealed interface RelativeApplyResult {
  /**
   * The result is an absolute pointer.
   *
   * @param rfc6901 The expected RFC 6901 string of the resolved [com.commonsware.kpointer.KPointer].
   */
  @Poko @Serializable @SerialName("pointer") public class Pointer(public val rfc6901: String) : RelativeApplyResult

  /**
   * The result is an array index (relative pointer ended with `#` at an integer segment).
   *
   * @param index The expected zero-based array index.
   */
  @Poko @Serializable @SerialName("index") public class Index(public val index: Int) : RelativeApplyResult

  /**
   * The result is an object member key (relative pointer ended with `#` at a non-integer segment).
   *
   * @param key The expected member key string.
   */
  @Poko @Serializable @SerialName("key") public class Key(public val key: String) : RelativeApplyResult

  /**
   * Applying the relative pointer is expected to fail.
   *
   * @param errorKind The canonical `errorKind` the failure must match, or `null` to accept any failure.
   */
  @Poko
  @Serializable
  @SerialName("error")
  public class Error(public val errorKind: String? = null) : RelativeApplyResult
}
