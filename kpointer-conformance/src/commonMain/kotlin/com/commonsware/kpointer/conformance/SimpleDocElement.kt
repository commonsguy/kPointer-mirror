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

import com.commonsware.kpointer.adapter.KpaElement
import com.commonsware.kpointer.adapter.KpaList
import com.commonsware.kpointer.adapter.KpaPrimitive
import com.commonsware.kpointer.adapter.KpaStruct
import com.commonsware.kpointer.adapter.SimpleElementFactory
import dev.drewhamilton.poko.Poko
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Adapter-neutral document node used to express input documents and expected values in algorithm conformance fixtures.
 *
 * Each subtype corresponds to one JSON value kind. Fixtures encode documents using the `"type"` discriminator field,
 * e.g. `{"type": "string", "value": "hello"}`.
 *
 * Use [toKpaElement] to convert to a [KpaElement] backed by [SimpleElementFactory], and [matches] to check whether a
 * [KpaElement] is structurally equal to this element.
 */
@Serializable
public sealed interface SimpleDocElement {
  /**
   * A string leaf value.
   *
   * @param value The string content.
   */
  @Poko @Serializable @SerialName("string") public class StringElement(public val value: String) : SimpleDocElement

  /**
   * A boolean leaf value.
   *
   * @param value The boolean content.
   */
  @Poko @Serializable @SerialName("boolean") public class BooleanElement(public val value: Boolean) : SimpleDocElement

  /**
   * An integer (long) leaf value.
   *
   * @param value The long content.
   */
  @Poko @Serializable @SerialName("long") public class LongElement(public val value: Long) : SimpleDocElement

  /**
   * A floating-point (double) leaf value.
   *
   * Use only when the value has a fractional component; use [LongElement] for integers to avoid round-trip ambiguity.
   *
   * @param value The double content.
   */
  @Poko @Serializable @SerialName("double") public class DoubleElement(public val value: Double) : SimpleDocElement

  /** A JSON null leaf value. */
  @Serializable @SerialName("null") public object NullElement : SimpleDocElement

  /**
   * An object (map) node.
   *
   * @param fields The key-to-element mapping.
   */
  @Poko
  @Serializable
  @SerialName("struct")
  public class StructElement(public val fields: Map<String, SimpleDocElement>) : SimpleDocElement

  /**
   * An array (list) node.
   *
   * @param elements The ordered list of elements.
   */
  @Poko
  @Serializable
  @SerialName("list")
  public class ListElement(public val elements: List<SimpleDocElement>) : SimpleDocElement
}

/**
 * Converts this [SimpleDocElement] into a [KpaElement] backed by [SimpleElementFactory].
 *
 * @return The corresponding [KpaElement].
 */
public fun SimpleDocElement.toKpaElement(): KpaElement =
  with(SimpleElementFactory) {
    when (this@toKpaElement) {
      is SimpleDocElement.StringElement -> value.toPrimitive()
      is SimpleDocElement.BooleanElement -> value.toPrimitive()
      is SimpleDocElement.LongElement -> value.toPrimitive()
      is SimpleDocElement.DoubleElement -> value.toPrimitive()
      is SimpleDocElement.NullElement -> nullPrimitive
      is SimpleDocElement.StructElement -> withMap(fields.mapValues { (_, v) -> v.toKpaElement() })
      is SimpleDocElement.ListElement -> withList(elements.map { it.toKpaElement() })
    }
  }

/**
 * Returns `true` if [element] is structurally equal to this [SimpleDocElement].
 *
 * Primitives are compared by type and value. Structs require identical key sets with recursively equal values. Lists
 * require identical lengths with recursively equal elements.
 *
 * @param element The [KpaElement] to test.
 * @return `true` when [element] matches this document element.
 */
public fun SimpleDocElement.matches(element: KpaElement): Boolean =
  when (this) {
    is SimpleDocElement.StringElement -> (element as? KpaPrimitive)?.stringOrNull == value
    is SimpleDocElement.BooleanElement -> (element as? KpaPrimitive)?.booleanOrNull == value
    is SimpleDocElement.LongElement -> (element as? KpaPrimitive)?.longOrNull == value
    is SimpleDocElement.DoubleElement -> (element as? KpaPrimitive)?.doubleOrNull == value
    is SimpleDocElement.NullElement -> (element as? KpaPrimitive)?.isNull == true
    is SimpleDocElement.StructElement -> {
      val struct = element as? KpaStruct ?: return false
      struct.keys == fields.keys && fields.all { (k, v) -> struct[k]?.let { v.matches(it) } == true }
    }
    is SimpleDocElement.ListElement -> {
      val list = element as? KpaList ?: return false
      list.size == elements.size && elements.indices.all { i -> elements[i].matches(list[i]) }
    }
  }
