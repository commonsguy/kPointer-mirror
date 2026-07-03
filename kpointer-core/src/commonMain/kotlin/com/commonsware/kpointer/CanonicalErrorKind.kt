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

package com.commonsware.kpointer

/**
 * Maps this core parse/relative failure to its canonical, language-neutral `errorKind` string.
 *
 * This is the single place the Kotlin [KPointerException] subtypes are translated into the language-neutral vocabulary
 * that the shared conformance fixtures assert against. [RelativeMalformedSyntax] intentionally collapses every
 * syntactic relative-pointer failure into one kind (`relative-malformed-syntax`).
 *
 * @return The canonical `errorKind` string for this exception.
 * @receiver The core exception raised while parsing a pointer string or applying a relative pointer.
 */
public fun KPointerException.canonicalErrorKind(): String =
  when (this) {
    is PointerMissingLeadingSlash -> "pointer-missing-leading-slash"
    is FragmentMissingHash -> "fragment-missing-hash"
    is FragmentMalformedPercentEncoding -> "fragment-malformed-percent-encoding"
    is DotEmptySegment -> "dot-empty-segment"
    is RelativeMalformedSyntax -> "relative-malformed-syntax"
    is RelativeLevelsExceedDepth -> "relative-levels-exceed-depth"
    is RelativeAdjustOnRoot -> "relative-adjust-on-root"
    is RelativeAdjustNonInteger -> "relative-adjust-non-integer"
    is RelativeNegativeIndex -> "relative-negative-index"
    is RelativeHashOnRoot -> "relative-hash-on-root"
  }
