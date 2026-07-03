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
 * A single syntax-layer parsing conformance fixture.
 *
 * Each fixture specifies a pointer string, the [SyntaxEncoding] to parse it with, and the [SyntaxParseExpect]
 * describing the expected outcome.
 *
 * @param name Unique fixture identifier.
 * @param description Optional human-readable description.
 * @param input The pointer string to parse.
 * @param encoding The encoding used to interpret [input].
 * @param expect The expected outcome of parsing [input].
 */
@Poko
@Serializable
public class SyntaxParseFixture(
  public val name: String,
  public val description: String? = null,
  public val input: String,
  public val encoding: SyntaxEncoding,
  public val expect: SyntaxParseExpect,
)

/** The encoding used to parse a pointer string in a [SyntaxParseFixture]. */
@Serializable
public enum class SyntaxEncoding {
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
public sealed interface SyntaxParseExpect {
  /**
   * Parsing succeeded and the pointer has the described properties.
   *
   * @param rfc6901 The expected result of [com.commonsware.kpointer.KPointer.toString].
   * @param fragment The expected result of [com.commonsware.kpointer.KPointer.toFragment].
   * @param dotNotation The expected result of [com.commonsware.kpointer.KPointer.toDotNotation], or `null` to skip this
   *   check (e.g. when a segment contains a literal dot).
   * @param depth The expected [com.commonsware.kpointer.KPointer.depth].
   * @param isRoot The expected [com.commonsware.kpointer.KPointer.isRoot].
   */
  @Poko
  @Serializable
  @SerialName("success")
  public class Success(
    public val rfc6901: String,
    public val fragment: String,
    public val dotNotation: String? = null,
    public val depth: Int,
    public val isRoot: Boolean,
  ) : SyntaxParseExpect

  /**
   * Parsing is expected to fail.
   *
   * @param errorKind The canonical `errorKind` the failure must match, or `null` to accept any failure.
   */
  @Poko @Serializable @SerialName("error") public class Error(public val errorKind: String? = null) : SyntaxParseExpect
}
