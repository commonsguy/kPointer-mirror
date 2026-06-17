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

@file:Suppress("LibraryEntitiesShouldNotBePublic")

package com.commonsware.kpointer.ksoup

import com.commonsware.kpointer.adapter.KpaElement
import com.commonsware.kpointer.adapter.KpaElementFactory
import com.commonsware.kpointer.adapter.KpaList
import com.commonsware.kpointer.adapter.KpaPrimitive
import com.commonsware.kpointer.adapter.KpaStruct
import com.commonsware.kpointer.adapter.SimpleElementFactory
import com.fleeksoft.ksoup.nodes.Attribute
import com.fleeksoft.ksoup.nodes.Element

/**
 * Adapter exposing a KSoup [Attribute] as a [KpaPrimitive].
 *
 * An attribute value is always treated as a string: [isString] is `true` and the other type predicates are `false`.
 * KSoup attribute values are never numbers, booleans, or null in the JSON-Pointer sense, so the numeric and boolean
 * accessors always return `null`.
 *
 * @param backing The underlying KSoup [Attribute].
 */
public class KsoupAttributeAdapter(public val backing: Attribute) : KpaPrimitive {
  /** Always `true`: KSoup attribute values are modeled as strings. */
  override val isString: Boolean
    get() = true

  /** Always `false`: KSoup attribute values are not modeled as booleans. */
  override val isBoolean: Boolean
    get() = false

  /** Always `false`: KSoup attribute values are not modeled as numbers. */
  override val isNumber: Boolean
    get() = false

  /** Always `false`: a present attribute is never JSON null. */
  override val isNull: Boolean
    get() = false

  /** The attribute's value. */
  override val stringOrNull: String?
    get() = backing.value

  /** Always `null`: KSoup attribute values are not modeled as booleans. */
  override val booleanOrNull: Boolean?
    get() = null

  /** Always `null`: KSoup attribute values are not modeled as numbers. */
  override val doubleOrNull: Double?
    get() = null

  /** Always `null`: KSoup attribute values are not modeled as numbers. */
  override val longOrNull: Long?
    get() = null

  /**
   * Returns the attribute's string value. Boolean attributes (those without a declared value) return `""` per KSoup's
   * contract.
   *
   * @return The attribute value.
   */
  override fun renderedString(): String = backing.value
}

/**
 * Adapter exposing a KSoup [Element] as a [KpaStruct].
 *
 * The struct's keys are the element's attribute names — KSoup's own iterator already excludes internal attributes
 * (those whose key starts with `/`) — followed by the distinct tag names of its child elements. When an attribute and a
 * child element share a name, the attribute wins and the like-named child elements are not reachable through that key.
 * A child tag that occurs once resolves to a nested [KsoupElementAdapter]; a child tag that occurs two or more times
 * resolves to a [KsoupElementListAdapter] over those elements in document order. Text and other non-element nodes are
 * not represented.
 *
 * @param backing The underlying KSoup [Element] (a KSoup `Document` is also an [Element]).
 */
public class KsoupElementAdapter(public val backing: Element) : KpaStruct {
  // Resolved once on first access: attributes first (so they win on a name clash), then grouped child elements.
  private val entries: Map<String, KpaElement> by lazy { buildEntries() }

  private fun buildEntries(): Map<String, KpaElement> {
    val result = LinkedHashMap<String, KpaElement>()

    for (attribute in backing.attributes()) {
      result[attribute.key] = KsoupAttributeAdapter(attribute)
    }

    val childrenByTag = LinkedHashMap<String, MutableList<Element>>()

    for (child in backing.children()) {
      childrenByTag.getOrPut(child.tagName()) { mutableListOf() }.add(child)
    }

    for ((tag, elements) in childrenByTag) {
      if (tag in result) continue

      result[tag] = if (elements.size == 1) KsoupElementAdapter(elements[0]) else KsoupElementListAdapter(elements)
    }

    return result
  }

  /**
   * @param key The key to look up.
   * @return The [KpaElement] for that attribute or child tag, or `null` if neither is present.
   */
  override fun get(key: String): KpaElement? = entries[key]

  /**
   * @param key The key to test.
   * @return `true` if [key] names a non-internal attribute or a child tag.
   */
  override fun contains(key: String): Boolean = key in entries

  /** The attribute names (excluding internal attributes) and distinct child tag names of [backing]. */
  override val keys: Set<String>
    get() = entries.keys

  /** @return A snapshot of the resolved key-to-value entries. */
  override fun toMap(): Map<String, KpaElement> = entries

  /** Always [SimpleElementFactory]; this module is read-only and never rebuilds via the factory. */
  override val factory: KpaElementFactory
    get() = SimpleElementFactory
}

/**
 * Adapter exposing a group of KSoup [Element]s that share a tag name as a [KpaList].
 *
 * Produced by [KsoupElementAdapter] when a child tag occurs two or more times. Each element is exposed as a
 * [KsoupElementAdapter].
 *
 * @param backing The underlying KSoup [Element]s in document order.
 */
public class KsoupElementListAdapter(public val backing: List<Element>) : KpaList {
  /**
   * @param index The zero-based position to retrieve.
   * @return The element at [index] as a [KsoupElementAdapter].
   */
  override fun get(index: Int): KpaElement = KsoupElementAdapter(backing[index])

  /** The number of elements in [backing]. */
  override val size: Int
    get() = backing.size

  /** @return Each backing element wrapped as a [KsoupElementAdapter]. */
  override fun toList(): List<KpaElement> = backing.map { KsoupElementAdapter(it) }

  /** Always [SimpleElementFactory]; this module is read-only and never rebuilds via the factory. */
  override val factory: KpaElementFactory
    get() = SimpleElementFactory
}
