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
 * A single algorithm-layer conformance fixture for pointer resolution.
 *
 * The runner constructs a [com.commonsware.kpointer.adapter.KpaElement] tree from [document], resolves [pointer]
 * against it, and compares the result to [expect].
 *
 * @property requiresCapability If non-null, the name of the capability a runner must declare to be accountable for this
 *   case; `null` means the case is mandatory for all runners.
 */
@Serializable
internal data class AlgorithmResolveFixture(
  val name: String,
  val description: String? = null,
  val requiresCapability: String? = null,
  val document: SimpleDocElement,
  val pointer: String,
  val expect: AlgorithmResolveExpect,
)

/** The expected outcome of a resolution operation in an [AlgorithmResolveFixture]. */
@Serializable
internal sealed interface AlgorithmResolveExpect {
  /** Resolution succeeded and the element at the pointer matches [element]. */
  @Serializable @SerialName("element") data class Element(val element: SimpleDocElement) : AlgorithmResolveExpect

  /** Resolution returned `null` (the key is absent from the document). */
  @Serializable @SerialName("absent") object Absent : AlgorithmResolveExpect

  /**
   * Resolution is expected to fail. [errorCode] is the canonical code (e.g. `"KP-3001"`) to match, or `null` for any.
   */
  @Serializable @SerialName("error") data class Error(val errorCode: String? = null) : AlgorithmResolveExpect
}
