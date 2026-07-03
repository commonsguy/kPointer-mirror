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
 * Returns the canonical error-kind string for this [KpaAccessError], as used in conformance fixture JSON files.
 *
 * [MutateListIndexNotInteger] and [MutateListIndexOutOfRange] intentionally map to the same string
 * (`mutate-invalid-list-index`); the two exception types exist only to preserve their distinct standard-library
 * supertypes.
 *
 * @return The canonical `errorKind` string for this failure.
 * @receiver The adapter failure raised while resolving or mutating a document.
 */
public fun KpaAccessError.canonicalErrorKind(): String =
  when (this) {
    is ResolveThroughPrimitive -> "resolve-through-primitive"
    is ResolveListIndexNotInteger -> "resolve-list-index-not-integer"
    is MutateRoot -> "mutate-root"
    is MutateRemoveAbsent -> "mutate-remove-absent"
    is MutateThroughNonContainer -> "mutate-through-non-container"
    is MutateListIndexNotInteger -> "mutate-invalid-list-index"
    is MutateListIndexOutOfRange -> "mutate-invalid-list-index"
    is MutateAppendTokenMisused -> "mutate-append-token-misused"
  }
