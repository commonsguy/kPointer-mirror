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
 * Maps this core parse/relative failure to its canonical conformance error code.
 *
 * This is the single place the Kotlin [KPointerException] subtypes are translated into the language-neutral vocabulary
 * that the shared conformance fixtures assert against. [RelativeMalformedSyntax] intentionally collapses every
 * syntactic relative-pointer failure into one code (`KP-2001`).
 *
 * @return The canonical `errorCode` string (e.g. `"KP-1001"`) for this exception.
 * @receiver The core exception raised while parsing a pointer string or applying a relative pointer.
 */
@Suppress("detekt:LibraryEntitiesShouldNotBePublic")
public fun KPointerException.canonicalErrorCode(): String =
  when (this) {
    is PointerMissingLeadingSlash -> "KP-1001"
    is FragmentMissingHash -> "KP-1002"
    is FragmentMalformedPercentEncoding -> "KP-1003"
    is JsAccessPathMalformed -> "KP-1004"
    is PointerInvalidTildeEscape -> "KP-1005"
    is RelativeMalformedSyntax -> "KP-2001"
    is RelativeLevelsExceedDepth -> "KP-2002"
    is RelativeAdjustOnRoot -> "KP-2003"
    is RelativeAdjustNonInteger -> "KP-2004"
    is RelativeNegativeIndex -> "KP-2005"
    is RelativeHashOnRoot -> "KP-2006"
  }
