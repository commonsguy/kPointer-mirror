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

import com.commonsware.kpointer.adapter.KpaAccessError
import com.commonsware.kpointer.adapter.MutateAppendTokenMisused
import com.commonsware.kpointer.adapter.MutateListIndexNotInteger
import com.commonsware.kpointer.adapter.MutateListIndexOutOfRange
import com.commonsware.kpointer.adapter.MutateRemoveAbsent
import com.commonsware.kpointer.adapter.MutateRoot
import com.commonsware.kpointer.adapter.MutateThroughNonContainer
import com.commonsware.kpointer.adapter.ResolveListIndexNotInteger
import com.commonsware.kpointer.adapter.ResolveThroughPrimitive

/**
 * Maps an adapter resolve/mutate failure to its canonical conformance `errorKind` string.
 *
 * `MutateListIndexNotInteger` and `MutateListIndexOutOfRange` intentionally map to the same kind
 * (`mutate-invalid-list-index`); the two exception types exist only to preserve their distinct standard-library
 * supertypes.
 *
 * The companion mapping for core parse/relative failures, `KPointerException.canonicalErrorKind()`, now lives in the
 * `kpointer-core` module and is imported where needed.
 *
 * @return The canonical `errorKind` string for this failure.
 * @receiver The adapter failure raised while resolving or mutating a document.
 */
internal fun KpaAccessError.canonicalErrorKind(): String =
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

/**
 * Decides a fixture outcome for an operation that failed as expected, honoring the fixture's optional `errorKind`.
 *
 * When [expected] is `null` the fixture accepts any failure. Otherwise the [actual] kind (mapped from the caught
 * exception, or `null` when the exception was not a recognized family member) must equal [expected].
 *
 * @param name The fixture name, echoed into the result.
 * @param expected The `errorKind` the fixture requires, or `null` to accept any failure.
 * @param actual The canonical `errorKind` of the caught exception, or `null` if it had none.
 * @return [ConformanceResult.Passed] when the failure is acceptable; [ConformanceResult.Failed] otherwise.
 */
internal fun checkErrorKind(name: String, expected: String?, actual: String?): ConformanceResult =
  if (expected == null || expected == actual) {
    ConformanceResult.Passed(name)
  } else {
    ConformanceResult.Failed(
      name = name,
      expected = "error kind '$expected'",
      actual = "error kind '${actual ?: "<none>"}'",
    )
  }
