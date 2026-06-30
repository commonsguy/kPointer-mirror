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

package com.commonsware.kpointer.yamlkt

import com.commonsware.kpointer.adapter.AbstractKpaList
import com.commonsware.kpointer.adapter.BackedKpaElement
import com.commonsware.kpointer.adapter.KpaElement
import com.commonsware.kpointer.adapter.KpaElementFactory
import com.commonsware.kpointer.adapter.KpaList
import com.commonsware.kpointer.adapter.KpaPrimitive
import com.commonsware.kpointer.adapter.KpaStruct
import com.commonsware.kpointer.adapter.RebuildableKpaList
import com.commonsware.kpointer.adapter.RebuildableKpaStruct
import com.commonsware.kpointer.adapter.requireBacking
import net.mamoe.yamlkt.YamlElement
import net.mamoe.yamlkt.YamlList
import net.mamoe.yamlkt.YamlLiteral
import net.mamoe.yamlkt.YamlMap
import net.mamoe.yamlkt.YamlNull
import net.mamoe.yamlkt.YamlPrimitive

private val BOOLEAN_LITERALS: Set<String> = setOf("true", "True", "TRUE", "false", "False", "FALSE")

private val TRUE_LITERALS: Set<String> = setOf("true", "True", "TRUE")

private val FALSE_LITERALS: Set<String> = setOf("false", "False", "FALSE")

/**
 * Common interface for all yamlkt adapters, exposing the underlying [YamlElement].
 *
 * Extends [BackedKpaElement] so the backing element is accessible through the shared interface and can be unwrapped via
 * [com.commonsware.kpointer.adapter.requireBacking]. Concrete adapters also implement one of [KpaStruct], [KpaList], or
 * [KpaPrimitive], which makes them subtypes of [KpaElement] via those interfaces.
 */
public interface YamlElementAdapter : BackedKpaElement<YamlElement>

/**
 * The single [KpaElementFactory] shared by every yamlkt adapter.
 *
 * Wraps typed primitive values as [YamlLiteral] (or [YamlNull] for the null primitive) and rebuilds [KpaStruct] /
 * [KpaList] instances as [YamlMapAdapter] / [YamlListAdapter] over freshly-built [YamlMap] / [YamlList] values. Unwraps
 * any incoming [KpaElement] via [toYamlElement].
 */
public object YamlElementFactory : KpaElementFactory {
  /** @return A [KpaPrimitive] wrapping [this] as a [YamlLiteral]. */
  override fun String.toPrimitive(): KpaPrimitive = YamlPrimitiveAdapter(YamlLiteral(this))

  /** @return A [KpaPrimitive] wrapping [this] as a [YamlLiteral] with content `"true"` or `"false"`. */
  override fun Boolean.toPrimitive(): KpaPrimitive = YamlPrimitiveAdapter(YamlLiteral(this.toString()))

  /** @return A [KpaPrimitive] wrapping [this] as a [YamlLiteral] with the decimal string of the value. */
  override fun Int.toPrimitive(): KpaPrimitive = YamlPrimitiveAdapter(YamlLiteral(this.toString()))

  /** @return A [KpaPrimitive] wrapping [this] as a [YamlLiteral] with the decimal string of the value. */
  override fun Long.toPrimitive(): KpaPrimitive = YamlPrimitiveAdapter(YamlLiteral(this.toString()))

  /** @return A [KpaPrimitive] wrapping [this] as a [YamlLiteral] with the decimal string of the value. */
  override fun Float.toPrimitive(): KpaPrimitive = YamlPrimitiveAdapter(YamlLiteral(this.toString()))

  /** @return A [KpaPrimitive] wrapping [this] as a [YamlLiteral] with the decimal string of the value. */
  override fun Double.toPrimitive(): KpaPrimitive = YamlPrimitiveAdapter(YamlLiteral(this.toString()))

  /** A pre-built [KpaPrimitive] representing [YamlNull]. */
  override val nullPrimitive: KpaPrimitive = YamlPrimitiveAdapter(YamlNull)

  /**
   * Builds a new [YamlMapAdapter] wrapping a fresh [YamlMap] whose keys are [YamlLiteral]s.
   *
   * @param map The key-to-value entries the returned struct should expose.
   * @return A new [YamlMapAdapter].
   */
  override fun withMap(map: Map<String, KpaElement>): RebuildableKpaStruct {
    val entries = LinkedHashMap<YamlElement, YamlElement>(map.size)

    for ((key, value) in map) {
      entries[YamlLiteral(key)] = value.toYamlElement()
    }

    return YamlMapAdapter(YamlMap(entries))
  }

  /**
   * Builds a new [YamlListAdapter] wrapping a fresh [YamlList] constructed from [list].
   *
   * @param list The values the returned list should expose.
   * @return A new [YamlListAdapter].
   */
  override fun withList(list: List<KpaElement>): RebuildableKpaList =
    YamlListAdapter(YamlList(list.map { it.toYamlElement() }))
}

/**
 * Adapter exposing a [YamlMap] as a [RebuildableKpaStruct].
 *
 * YAML maps may contain non-string (compound) keys; this adapter exposes only entries whose key is a [YamlLiteral].
 * Entries with compound keys remain reachable via the [backing] property.
 *
 * [com.commonsware.kpointer.adapter.AbstractKpaStructMap] is not used here because [YamlMap] keys are [YamlElement]s
 * rather than [String]s, so key lookup and enumeration must be implemented directly.
 *
 * @param backing The underlying [YamlMap].
 */
public class YamlMapAdapter(public override val backing: YamlMap) : YamlElementAdapter, RebuildableKpaStruct {
  /**
   * @param key The key to look up.
   * @return The [KpaElement] at [key] when a literal-keyed entry matches, or `null` if no literal-keyed entry has that
   *   key.
   */
  override fun get(key: String): KpaElement? {
    for ((k, v) in backing) {
      if (k is YamlLiteral && k.content == key) return v.toKpaElement()
    }

    return null
  }

  /**
   * @param key The key to check.
   * @return `true` if a literal-keyed entry in [backing] has that key.
   */
  override fun contains(key: String): Boolean {
    for (k in backing.keys) {
      if (k is YamlLiteral && k.content == key) return true
    }

    return false
  }

  /** The set of literal-string keys in [backing]. Compound keys are filtered out. */
  override val keys: Set<String>
    get() = backing.keys.mapNotNullTo(LinkedHashSet()) { (it as? YamlLiteral)?.content }

  /** @return A snapshot of the literal-keyed entries of [backing], in insertion order. */
  override fun toMap(): Map<String, KpaElement> {
    val result = LinkedHashMap<String, KpaElement>()

    for ((k, v) in backing) {
      if (k is YamlLiteral) result[k.content] = v.toKpaElement()
    }

    return result
  }

  /** Always [YamlElementFactory]. */
  override val factory: KpaElementFactory
    get() = YamlElementFactory

  /**
   * Returns the [YamlMap] backing this adapter as a [YamlElement].
   *
   * @return The backing [YamlMap].
   */
  public fun toYamlElement(): YamlElement = backing
}

/**
 * Adapter exposing a [YamlList] as a [RebuildableKpaList].
 *
 * Extends [AbstractKpaList] which handles index access, size, and list enumeration. Navigation is performed through the
 * adapter machinery; [backing] is exposed for callers that need the raw [YamlList].
 *
 * @param backing The underlying [YamlList].
 */
public class YamlListAdapter(public override val backing: YamlList) :
  AbstractKpaList<YamlElement>(backing), YamlElementAdapter, RebuildableKpaList {

  /** @param element The [YamlElement] to wrap. @return The element wrapped as a [KpaElement]. */
  override fun wrapElement(element: YamlElement): KpaElement = element.toKpaElement()

  /** Always [YamlElementFactory]. */
  override val factory: KpaElementFactory
    get() = YamlElementFactory

  /**
   * Returns the [YamlList] backing this adapter as a [YamlElement].
   *
   * @return The backing [YamlList].
   */
  public fun toYamlElement(): YamlElement = backing
}

/**
 * Adapter exposing a [YamlPrimitive] (including [YamlNull]) as a [KpaPrimitive].
 *
 * Primitive typing follows the YAML 1.2 core schema:
 * - [isBoolean] is `true` only for literals whose content is one of `true`, `True`, `TRUE`, `false`, `False`, `FALSE`.
 * - [isNumber] is `true` for literals whose content parses via [String.toLongOrNull] or [String.toDoubleOrNull] and is
 *   not already classified as a boolean.
 * - [isString] is `true` for any non-boolean, non-numeric [YamlLiteral].
 *
 * @param backing The underlying [YamlPrimitive].
 */
public class YamlPrimitiveAdapter(public override val backing: YamlPrimitive) : YamlElementAdapter, KpaPrimitive {

  private val literalContent: String?
    get() = (backing as? YamlLiteral)?.content

  /** `true` if [backing] is a [YamlLiteral] whose content is not a YAML 1.2 boolean or number. */
  override val isString: Boolean
    get() = backing is YamlLiteral && !isBoolean && !isNumber

  /** `true` if [backing] is a [YamlLiteral] whose content matches a YAML 1.2 boolean literal. */
  override val isBoolean: Boolean
    get() = literalContent in BOOLEAN_LITERALS

  /**
   * The literal content when this primitive classifies as a YAML 1.2 number; `null` otherwise.
   *
   * Returns `null` for booleans, for [YamlNull] (no literal content), and for literals whose content parses as neither
   * [Long] nor [Double].
   */
  private val numericLiteralContent: String?
    get() {
      if (isBoolean) return null

      val content = literalContent ?: return null

      return if (content.toLongOrNull() != null || content.toDoubleOrNull() != null) content else null
    }

  /** `true` if [backing] is a non-boolean [YamlLiteral] whose content parses as [Long] or [Double]. */
  override val isNumber: Boolean
    get() = numericLiteralContent != null

  /** `true` if [backing] is [YamlNull]. */
  override val isNull: Boolean
    get() = backing is YamlNull

  /** The literal content if [isString]; `null` otherwise. */
  override val stringOrNull: String?
    get() = if (isString) literalContent else null

  /** `true`/`false` parsed from the matching YAML 1.2 boolean literal; `null` if [isBoolean] is `false`. */
  override val booleanOrNull: Boolean?
    get() =
      when (literalContent) {
        in TRUE_LITERALS -> true
        in FALSE_LITERALS -> false
        else -> null
      }

  /** The literal content parsed as [Double] if [isNumber]; `null` otherwise. */
  override val doubleOrNull: Double?
    get() = numericLiteralContent?.toDoubleOrNull()

  /** The literal content parsed as [Long] if [isNumber] and the content has no fractional part; `null` otherwise. */
  override val longOrNull: Long?
    get() = numericLiteralContent?.toLongOrNull()

  /**
   * Returns the literal content for [YamlLiteral]; `"null"` for [YamlNull].
   *
   * @return The rendered string value.
   */
  override fun renderedString(): String =
    when (backing) {
      is YamlNull -> "null"
      is YamlLiteral -> backing.content
    }

  /**
   * Returns the [YamlPrimitive] backing this adapter as a [YamlElement].
   *
   * @return The backing [YamlPrimitive].
   */
  public fun toYamlElement(): YamlElement = backing
}

/**
 * Wraps this [YamlElement] in the appropriate [YamlElementAdapter].
 *
 * [YamlNull] is a [YamlPrimitive], so the `is YamlPrimitive` branch catches it.
 *
 * @return A [YamlElementAdapter] wrapping this element.
 */
public fun YamlElement.toKpaElement(): KpaElement =
  when (this) {
    is YamlMap -> YamlMapAdapter(this)
    is YamlList -> YamlListAdapter(this)
    is YamlPrimitive -> YamlPrimitiveAdapter(this)
  }

/**
 * Returns the [YamlElement] backing [this] adapter, or throws if [this] is not a [YamlElementAdapter].
 *
 * @return The backing [YamlElement].
 */
public fun KpaElement.toYamlElement(): YamlElement = requireBacking("yamlkt")

/**
 * Wraps this [YamlMap] in a [YamlMapAdapter].
 *
 * @return A [YamlMapAdapter] backed by [this].
 */
public fun YamlMap.asKpaStruct(): YamlMapAdapter = YamlMapAdapter(this)

/**
 * Wraps this [YamlList] in a [YamlListAdapter].
 *
 * @return A [YamlListAdapter] backed by [this].
 */
public fun YamlList.asKpaList(): YamlListAdapter = YamlListAdapter(this)
