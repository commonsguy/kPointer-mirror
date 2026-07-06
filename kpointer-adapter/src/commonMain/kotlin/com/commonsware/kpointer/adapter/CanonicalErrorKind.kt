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

package com.commonsware.kpointer.adapter

/**
 * Returns the canonical conformance error code for this [KpaAccessError], as used in conformance fixture JSON files.
 *
 * [MutateListIndexNotInteger] and [MutateListIndexOutOfRange] intentionally map to the same code (`KP-4004`); the two
 * exception types exist only to preserve their distinct standard-library supertypes.
 *
 * @return The canonical `errorCode` string (e.g. `"KP-3001"`) for this failure.
 * @receiver The adapter failure raised while resolving or mutating a document.
 */
@Suppress("detekt:LibraryEntitiesShouldNotBePublic")
public fun KpaAccessError.canonicalErrorCode(): String =
  when (this) {
    is ResolveThroughPrimitive -> "KP-3001"
    is ResolveListIndexNotInteger -> "KP-3002"
    is MutateRoot -> "KP-4001"
    is MutateRemoveAbsent -> "KP-4002"
    is MutateThroughNonContainer -> "KP-4003"
    is MutateListIndexNotInteger -> "KP-4004"
    is MutateListIndexOutOfRange -> "KP-4004"
    is MutateAppendTokenMisused -> "KP-4005"
  }
