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

@file:Suppress("LibraryEntitiesShouldNotBePublic")

package com.commonsware.kpointer

/**
 * Base type for every failure kPointer raises while parsing a pointer string or applying a Relative JSON Pointer.
 *
 * Extends [IllegalArgumentException] so that callers that catch `IllegalArgumentException` continue to work unchanged.
 * Each subtype corresponds to one distinct, documented failure reason. This is the Kotlin *materialization* of the
 * conformance error vocabulary; the mapping from these subtypes to the canonical `errorCode` strings lives in
 * [canonicalErrorCode].
 *
 * @param message A human-readable description of the failure.
 */
public sealed class KPointerException(message: String) : IllegalArgumentException(message)

/**
 * A strict RFC 6901 pointer string did not start with `/` (and was not the empty string).
 *
 * @param message A human-readable description of the failure.
 */
public class PointerMissingLeadingSlash(message: String) : KPointerException(message)

/**
 * A URI fragment pointer string did not start with `#`.
 *
 * @param message A human-readable description of the failure.
 */
public class FragmentMissingHash(message: String) : KPointerException(message)

/**
 * A URI fragment pointer string contained a truncated or otherwise invalid `%XX` percent-encoding sequence.
 *
 * @param message A human-readable description of the failure.
 */
public class FragmentMalformedPercentEncoding(message: String) : KPointerException(message)

/**
 * A JavaScript access path string was syntactically malformed: an unterminated bracket or quote, an empty bracket, a
 * dangling backslash, junk after a closing quote, or an empty/leading/trailing/double-dot segment.
 *
 * @param message A human-readable description of the failure.
 */
public class JsAccessPathMalformed(message: String) : KPointerException(message)

/**
 * A JSON Pointer segment contained a `~` not immediately followed by `0` or `1` (including a trailing `~`), an invalid
 * escape sequence per RFC 6901's `escaped` grammar rule.
 *
 * @param message A human-readable description of the failure.
 */
public class PointerInvalidTildeEscape(message: String) : KPointerException(message)

/**
 * A Relative JSON Pointer string was syntactically malformed (empty, no leading non-negative integer, a leading-zero
 * number, a malformed index adjustment, or unexpected trailing characters).
 *
 * @param message A human-readable description of the failure.
 */
public class RelativeMalformedSyntax(message: String) : KPointerException(message)

/**
 * A Relative JSON Pointer requested more levels up than the base pointer's depth.
 *
 * @param message A human-readable description of the failure.
 */
public class RelativeLevelsExceedDepth(message: String) : KPointerException(message)

/**
 * A Relative JSON Pointer applied an index adjustment (`+N`/`-N`) when the traversed pointer was the root.
 *
 * @param message A human-readable description of the failure.
 */
public class RelativeAdjustOnRoot(message: String) : KPointerException(message)

/**
 * A Relative JSON Pointer applied an index adjustment (`+N`/`-N`) to a segment that is not a non-negative integer.
 *
 * kPointer represents array indices as [Int], so this is also raised when the segment, or the index the adjustment
 * would produce, is larger than [Int.MAX_VALUE] and is therefore not an index kPointer can represent.
 *
 * @param message A human-readable description of the failure.
 */
public class RelativeAdjustNonInteger(message: String) : KPointerException(message)

/**
 * A Relative JSON Pointer index adjustment (`+N`/`-N`) produced a negative index.
 *
 * @param message A human-readable description of the failure.
 */
public class RelativeNegativeIndex(message: String) : KPointerException(message)

/**
 * A Relative JSON Pointer used the `#` suffix when the resolved pointer was the root.
 *
 * @param message A human-readable description of the failure.
 */
public class RelativeHashOnRoot(message: String) : KPointerException(message)
