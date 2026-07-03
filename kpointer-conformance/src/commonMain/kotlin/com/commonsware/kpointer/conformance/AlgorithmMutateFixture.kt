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
 * A single algorithm-layer conformance fixture for pointer-based mutation.
 *
 * The runner constructs a [com.commonsware.kpointer.adapter.RebuildableKpaStruct] from [document] using
 * [SimpleElementFactory][com.commonsware.kpointer.adapter.SimpleElementFactory], applies each [AlgorithmMutation] in
 * [mutations] in order, and compares the result to [expect].
 *
 * @param name Unique fixture identifier.
 * @param description Optional human-readable description.
 * @param document The initial document root (must be a [SimpleDocElement.StructElement]).
 * @param mutations The ordered list of mutations to apply.
 * @param expect The expected outcome after all mutations have been applied.
 */
@Poko
@Serializable
public class AlgorithmMutateFixture(
  public val name: String,
  public val description: String? = null,
  public val document: SimpleDocElement,
  public val mutations: List<AlgorithmMutation>,
  public val expect: AlgorithmMutateExpect,
)

/** A single mutation step within an [AlgorithmMutateFixture]. */
@Serializable
public sealed interface AlgorithmMutation {
  /**
   * Set the element at [pointer] to [value].
   *
   * @param pointer The RFC 6901 pointer string identifying the target location.
   * @param value The new element to place at [pointer].
   */
  @Poko
  @Serializable
  @SerialName("set")
  public class Set(public val pointer: String, public val value: SimpleDocElement) : AlgorithmMutation

  /**
   * Remove the element at [pointer].
   *
   * @param pointer The RFC 6901 pointer string identifying the element to remove.
   */
  @Poko @Serializable @SerialName("remove") public class Remove(public val pointer: String) : AlgorithmMutation
}

/** The expected outcome of applying all mutations in an [AlgorithmMutateFixture]. */
@Serializable
public sealed interface AlgorithmMutateExpect {
  /**
   * All mutations succeeded and the resulting document matches [document].
   *
   * @param document The expected document after all mutations.
   */
  @Poko
  @Serializable
  @SerialName("document")
  public class Document(public val document: SimpleDocElement) : AlgorithmMutateExpect

  /**
   * At least one mutation is expected to fail (e.g. invalid pointer or missing key).
   *
   * @param errorKind The canonical `errorKind` the failure must match, or `null` to accept any failure.
   */
  @Poko
  @Serializable
  @SerialName("error")
  public class Error(public val errorKind: String? = null) : AlgorithmMutateExpect
}
