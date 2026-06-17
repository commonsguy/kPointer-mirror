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
 * Adapter exposing a string derived from a KSoup [Element] — for example the result of `ownText()`, `text()`,
 * `wholeText()`, `wholeOwnText()`, or `html()` — as a [KpaPrimitive].
 *
 * The value is always treated as a string: [isString] is `true` and the other type predicates are `false`. The numeric
 * and boolean accessors always return `null`.
 *
 * @param backing The derived string value.
 */
public class KsoupTextAdapter(public val backing: String) : KpaPrimitive {
  /** Always `true`: derived KSoup text and markup are modeled as strings. */
  override val isString: Boolean
    get() = true

  /** Always `false`: derived KSoup text and markup are not modeled as booleans. */
  override val isBoolean: Boolean
    get() = false

  /** Always `false`: derived KSoup text and markup are not modeled as numbers. */
  override val isNumber: Boolean
    get() = false

  /** Always `false`: a derived string is never JSON null. */
  override val isNull: Boolean
    get() = false

  /** The backing string value. */
  override val stringOrNull: String?
    get() = backing

  /** Always `null`: derived KSoup text and markup are not modeled as booleans. */
  override val booleanOrNull: Boolean?
    get() = null

  /** Always `null`: derived KSoup text and markup are not modeled as numbers. */
  override val doubleOrNull: Double?
    get() = null

  /** Always `null`: derived KSoup text and markup are not modeled as numbers. */
  override val longOrNull: Long?
    get() = null

  /**
   * Returns the backing string value.
   *
   * @return The derived string value.
   */
  override fun renderedString(): String = backing
}

private const val OWN_TEXT = "=ownText"
private const val TEXT = "=text"
private const val WHOLE_TEXT = "=wholeText"
private const val WHOLE_OWN_TEXT = "=wholeOwnText"
private const val HTML = "=html"
private const val OUTER_HTML = "=outerHtml"
private val TEXT_ACCESSOR_KEYS = setOf(OWN_TEXT, TEXT, WHOLE_TEXT, WHOLE_OWN_TEXT, HTML, OUTER_HTML)
private const val CHILD_PREFIX = "=child:"
private const val CHILDREN_PREFIX = "=children:"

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
 * In addition to those data keys, [get] and [contains] recognize a reserved set of synthetic `=`-prefixed accessors
 * that are **not** listed in [keys] or [toMap]: `=ownText`, `=text`, `=wholeText`, `=wholeOwnText`, `=html`, and
 * `=outerHtml` each resolve to a [KsoupTextAdapter] built from the like-named [Element] method (`=outerHtml` from
 * `outerHtml()`, the element's serialized markup including its own tags). A key of the form `=child:NAME` resolves to
 * the child element(s) named `NAME`, ignoring any attribute of the same name — the opposite of the default
 * attribute-wins tiebreak — and follows the same single-vs-repeat rule (one match resolves to a nested
 * [KsoupElementAdapter]; two or more resolve to a [KsoupElementListAdapter]). A key of the form `=children:NAME` also
 * ignores a like-named attribute but is shape-stable: when it resolves it is always a [KsoupElementListAdapter] (never
 * a collapsed single struct), and it resolves to `null` when no child is named `NAME` — so [contains] is `true` for a
 * `=children:` key exactly when at least one such child exists.
 *
 * @param backing The underlying KSoup [Element] (a KSoup `Document` is also an [Element]).
 */
public class KsoupElementAdapter(public val backing: Element) : KpaStruct {
  // Resolved once on first access: attributes first (so they win on a name clash), then grouped child elements.
  private val entries: Map<String, KpaElement> by lazy { buildEntries() }

  // Children grouped by tag in document order, un-collapsed. Single source of truth for child resolution:
  // backs both the collapsing =child: path and the always-a-list =children: path.
  private val childrenByTag: Map<String, List<Element>> by lazy { buildChildrenByTag() }

  // Children only, grouped by tag, with no attribute merge. Backs =child: disambiguation.
  private val childEntries: Map<String, KpaElement> by lazy { buildChildEntries() }

  private fun buildChildrenByTag(): Map<String, List<Element>> {
    val result = LinkedHashMap<String, MutableList<Element>>()

    for (child in backing.children()) {
      result.getOrPut(child.tagName()) { mutableListOf() }.add(child)
    }

    return result
  }

  private fun buildChildEntries(): Map<String, KpaElement> {
    val result = LinkedHashMap<String, KpaElement>()

    for ((tag, elements) in childrenByTag) {
      result[tag] = if (elements.size == 1) KsoupElementAdapter(elements[0]) else KsoupElementListAdapter(elements)
    }

    return result
  }

  private fun buildEntries(): Map<String, KpaElement> {
    val result = LinkedHashMap<String, KpaElement>()

    for (attribute in backing.attributes()) {
      result[attribute.key] = KsoupAttributeAdapter(attribute)
    }

    for ((tag, element) in childEntries) {
      if (tag in result) continue

      result[tag] = element
    }

    return result
  }

  /**
   * Resolves [key] to a [KpaElement]. A reserved text accessor (`=ownText`, `=text`, `=wholeText`, `=wholeOwnText`, or
   * `=html`) yields a [KsoupTextAdapter] built from the like-named [Element] method. Any other key resolves to the
   * matching attribute or child tag.
   *
   * @param key The key to look up.
   * @return The [KpaElement] for that reserved accessor, attribute, or child tag, or `null` if none is present.
   */
  override fun get(key: String): KpaElement? =
    when {
      key.startsWith(CHILDREN_PREFIX) ->
        childrenByTag[key.removePrefix(CHILDREN_PREFIX)]?.let { KsoupElementListAdapter(it) }
      key.startsWith(CHILD_PREFIX) -> childEntries[key.removePrefix(CHILD_PREFIX)]
      key == OWN_TEXT -> KsoupTextAdapter(backing.ownText())
      key == TEXT -> KsoupTextAdapter(backing.text())
      key == WHOLE_TEXT -> KsoupTextAdapter(backing.wholeText())
      key == WHOLE_OWN_TEXT -> KsoupTextAdapter(backing.wholeOwnText())
      key == HTML -> KsoupTextAdapter(backing.html())
      key == OUTER_HTML -> KsoupTextAdapter(backing.outerHtml())
      else -> entries[key]
    }

  /**
   * @param key The key to test.
   * @return `true` if [key] is a `=child:` reference to a present child, a reserved text accessor, a non-internal
   *   attribute, or a child tag.
   */
  override fun contains(key: String): Boolean =
    when {
      key.startsWith(CHILDREN_PREFIX) -> key.removePrefix(CHILDREN_PREFIX) in childrenByTag
      key.startsWith(CHILD_PREFIX) -> key.removePrefix(CHILD_PREFIX) in childEntries
      else -> key in TEXT_ACCESSOR_KEYS || key in entries
    }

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
