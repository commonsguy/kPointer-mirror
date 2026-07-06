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
 * A single algorithm-layer conformance fixture for pointer-based mutation.
 *
 * The runner constructs a [com.commonsware.kpointer.adapter.RebuildableKpaStruct] from [document], applies each
 * [AlgorithmMutation] in [mutations] in order, and compares the result to [expect].
 *
 * @property requiresCapability If non-null, the name of the capability a runner must declare to be accountable for this
 *   case; `null` means the case is mandatory for all runners.
 */
@Serializable
internal data class AlgorithmMutateFixture(
  val name: String,
  val description: String? = null,
  val requiresCapability: String? = null,
  val document: SimpleDocElement,
  val mutations: List<AlgorithmMutation>,
  val expect: AlgorithmMutateExpect,
)

/** A single mutation step within an [AlgorithmMutateFixture]. */
@Serializable
internal sealed interface AlgorithmMutation {
  /** Set the element at [pointer] to [value]. */
  @Serializable @SerialName("set") data class Set(val pointer: String, val value: SimpleDocElement) : AlgorithmMutation

  /** Remove the element at [pointer]. */
  @Serializable @SerialName("remove") data class Remove(val pointer: String) : AlgorithmMutation
}

/** The expected outcome of applying all mutations in an [AlgorithmMutateFixture]. */
@Serializable
internal sealed interface AlgorithmMutateExpect {
  /** All mutations succeeded and the resulting document matches [document]. */
  @Serializable @SerialName("document") data class Document(val document: SimpleDocElement) : AlgorithmMutateExpect

  /**
   * At least one mutation is expected to fail. [errorCode] is the canonical code (e.g. `"KP-4001"`) to match, or `null`
   * for any.
   */
  @Serializable @SerialName("error") data class Error(val errorCode: String? = null) : AlgorithmMutateExpect
}
