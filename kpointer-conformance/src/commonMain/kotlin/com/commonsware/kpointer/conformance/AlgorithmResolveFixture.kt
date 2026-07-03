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
 * A single algorithm-layer conformance fixture for pointer resolution.
 *
 * The runner constructs a [com.commonsware.kpointer.adapter.KpaElement] tree from [document] using
 * [SimpleElementFactory][com.commonsware.kpointer.adapter.SimpleElementFactory], resolves [pointer] against it, and
 * compares the result to [expect].
 *
 * @param name Unique fixture identifier.
 * @param description Optional human-readable description.
 * @param document The root document element (typically a [SimpleDocElement.StructElement] or
 *   [SimpleDocElement.ListElement]).
 * @param pointer The pointer string to resolve (RFC 6901, fragment, or dot-notation).
 * @param expect The expected resolution outcome.
 */
@Poko
@Serializable
public class AlgorithmResolveFixture(
  public val name: String,
  public val description: String? = null,
  public val document: SimpleDocElement,
  public val pointer: String,
  public val expect: AlgorithmResolveExpect,
)

/** The expected outcome of a resolution operation in an [AlgorithmResolveFixture]. */
@Serializable
public sealed interface AlgorithmResolveExpect {
  /**
   * Resolution succeeded and the element at the pointer matches [element].
   *
   * @param element The expected element.
   */
  @Poko
  @Serializable
  @SerialName("element")
  public class Element(public val element: SimpleDocElement) : AlgorithmResolveExpect

  /** Resolution returned `null` (the key is absent from the document). */
  @Serializable @SerialName("absent") public object Absent : AlgorithmResolveExpect

  /**
   * Resolution is expected to fail (e.g. navigating through a primitive).
   *
   * @param errorKind The canonical `errorKind` the failure must match, or `null` to accept any failure.
   */
  @Poko
  @Serializable
  @SerialName("error")
  public class Error(public val errorKind: String? = null) : AlgorithmResolveExpect
}
