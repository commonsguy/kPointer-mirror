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

package com.commonsware.kpointer.kxs

import com.commonsware.kpointer.adapter.KpaElement
import com.commonsware.kpointer.adapter.KpaElementFactory
import com.commonsware.kpointer.adapter.KpaList
import com.commonsware.kpointer.adapter.KpaPrimitive
import com.commonsware.kpointer.adapter.KpaStruct
import com.commonsware.kpointer.adapter.get
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

/**
 * Common interface for all kxs adapters, exposing the underlying [JsonElement].
 *
 * Concrete adapters also implement one of [KpaStruct], [KpaList], or [KpaPrimitive], which makes them subtypes of
 * [KpaElement] via those interfaces.
 */
public interface JsonElementAdapter {
  /** The backing kotlinx.serialization element. */
  public val backing: JsonElement
}

/**
 * The single [KpaElementFactory] shared by every kxs adapter.
 *
 * Wraps typed primitive values via [JsonPrimitive] constructors and rebuilds [KpaStruct] / [KpaList] instances as
 * [JsonObjectAdapter] / [JsonArrayAdapter] over freshly-built [JsonObject] / [JsonArray] values. Unwraps any incoming
 * [KpaElement] via [toKpaElement].
 */
public object JsonElementFactory : KpaElementFactory {
  /** @return A [KpaPrimitive] wrapping [this] as a [JsonPrimitive]. */
  override fun String.toPrimitive(): KpaPrimitive = JsonPrimitiveAdapter(JsonPrimitive(this))

  /** @return A [KpaPrimitive] wrapping [this] as a [JsonPrimitive]. */
  override fun Boolean.toPrimitive(): KpaPrimitive = JsonPrimitiveAdapter(JsonPrimitive(this))

  /** @return A [KpaPrimitive] wrapping [this] as a [JsonPrimitive]. */
  override fun Int.toPrimitive(): KpaPrimitive = JsonPrimitiveAdapter(JsonPrimitive(this))

  /** @return A [KpaPrimitive] wrapping [this] as a [JsonPrimitive]. */
  override fun Long.toPrimitive(): KpaPrimitive = JsonPrimitiveAdapter(JsonPrimitive(this))

  /** @return A [KpaPrimitive] wrapping [this] as a [JsonPrimitive]. */
  override fun Float.toPrimitive(): KpaPrimitive = JsonPrimitiveAdapter(JsonPrimitive(this))

  /** @return A [KpaPrimitive] wrapping [this] as a [JsonPrimitive]. */
  override fun Double.toPrimitive(): KpaPrimitive = JsonPrimitiveAdapter(JsonPrimitive(this))

  /** A pre-built [KpaPrimitive] representing [JsonNull]. */
  override val nullPrimitive: KpaPrimitive = JsonPrimitiveAdapter(JsonNull)

  /**
   * Builds a new [JsonObjectAdapter] wrapping a fresh [JsonObject] constructed from [map].
   *
   * @param map The key-to-value entries the returned struct should expose.
   * @return A new [JsonObjectAdapter].
   */
  override fun withMap(map: Map<String, KpaElement>): KpaStruct =
    JsonObjectAdapter(JsonObject(map.mapValues { (_, v) -> v.toJsonElement() }))

  /**
   * Builds a new [JsonArrayAdapter] wrapping a fresh [JsonArray] constructed from [list].
   *
   * @param list The values the returned list should expose.
   * @return A new [JsonArrayAdapter].
   */
  override fun withList(list: List<KpaElement>): KpaList = JsonArrayAdapter(JsonArray(list.map { it.toJsonElement() }))
}

/**
 * Adapter exposing a [JsonObject] as a [KpaStruct].
 *
 * @param backing The underlying [JsonObject].
 */
public class JsonObjectAdapter(public override val backing: JsonObject) : JsonElementAdapter, KpaStruct {
  /**
   * @param key The key to look up.
   * @return The [KpaElement] at [key], or `null` if the key is absent.
   */
  override fun get(key: String): KpaElement? = backing[key]?.toKpaElement()

  /**
   * @param key The key to check.
   * @return `true` if [key] is present in the backing [JsonObject].
   */
  override fun contains(key: String): Boolean = key in backing

  /** The set of keys in the backing [JsonObject]. */
  override val keys: Set<String>
    get() = backing.keys

  /** @return The backing [JsonObject] contents as a [Map] of [KpaElement] values. */
  override fun toMap(): Map<String, KpaElement> = backing.mapValues { (_, v) -> v.toKpaElement() }

  /** Always [JsonElementFactory]. */
  override val factory: KpaElementFactory
    get() = JsonElementFactory
}

/**
 * Adapter exposing a [JsonArray] as a [KpaList].
 *
 * @param backing The underlying [JsonArray].
 */
public class JsonArrayAdapter(public override val backing: JsonArray) : JsonElementAdapter, KpaList {
  /**
   * @param index The zero-based position to retrieve.
   * @return The [KpaElement] at [index].
   */
  override fun get(index: Int): KpaElement = backing[index].toKpaElement()

  /** The number of elements in the backing [JsonArray]. */
  override val size: Int
    get() = backing.size

  /** @return The backing [JsonArray] contents as a [List] of [KpaElement] values. */
  override fun toList(): List<KpaElement> = backing.map { it.toKpaElement() }

  /** Always [JsonElementFactory]. */
  override val factory: KpaElementFactory
    get() = JsonElementFactory
}

/**
 * Adapter exposing a [JsonPrimitive] (including [JsonNull]) as a [KpaPrimitive].
 *
 * @param backing The underlying [JsonPrimitive].
 */
public class JsonPrimitiveAdapter(public override val backing: JsonPrimitive) : JsonElementAdapter, KpaPrimitive {
  /** `true` if [backing] was constructed with a string value. */
  override val isString: Boolean
    get() = backing.isString

  /** `true` if [backing] is a non-string whose content parses as a boolean (`"true"` or `"false"`). */
  override val isBoolean: Boolean
    get() = !backing.isString && backing.booleanOrNull != null

  /** `true` if [backing] is a non-string, non-boolean value whose content parses as a [Double]. */
  override val isNumber: Boolean
    get() = !backing.isString && backing.doubleOrNull != null && backing.booleanOrNull == null

  /** `true` if [backing] is [JsonNull]. */
  override val isNull: Boolean
    get() = backing is JsonNull

  /** The unquoted string content if [isString]; `null` otherwise. */
  override val stringOrNull: String?
    get() = if (isString) backing.content else null

  /** The boolean value if [isBoolean]; `null` otherwise. */
  override val booleanOrNull: Boolean?
    get() = if (isBoolean) backing.booleanOrNull else null

  /** The numeric value as [Double] if [isNumber]; `null` otherwise. */
  override val doubleOrNull: Double?
    get() = if (isNumber) backing.doubleOrNull else null

  /** The numeric value as [Long] if [isNumber] and the content is integer-representable; `null` otherwise. */
  override val longOrNull: Long?
    get() = if (isNumber) backing.longOrNull else null

  /** The unquoted string content for strings; the JSON-literal representation for all other types. */
  override fun renderedString(): String = if (isString) backing.content else backing.toString()
}

/**
 * Wraps this [JsonElement] in the appropriate [JsonElementAdapter].
 *
 * [JsonNull] is a subtype of [JsonPrimitive], so the `is JsonPrimitive` branch catches it.
 *
 * @return A [JsonElementAdapter] wrapping this element.
 */
public fun JsonElement.toKpaElement(): KpaElement =
  when (this) {
    is JsonObject -> JsonObjectAdapter(this)
    is JsonArray -> JsonArrayAdapter(this)
    is JsonPrimitive -> JsonPrimitiveAdapter(this)
  }

/**
 * Returns the [JsonElement] backing [this] adapter, or throws if [this] is not a [JsonElementAdapter].
 *
 * @return The backing [JsonElement].
 */
public fun KpaElement.toJsonElement(): JsonElement =
  when (this) {
    is JsonElementAdapter -> backing
    else -> error("cannot convert non-kxs KpaElement to JsonElement: ${this::class.simpleName}")
  }

/**
 * Wraps this [JsonObject] in a [JsonObjectAdapter].
 *
 * @return A [JsonObjectAdapter] backed by [this].
 */
public fun JsonObject.asKpaStruct(): JsonObjectAdapter = JsonObjectAdapter(this)

/**
 * Wraps this [JsonArray] in a [JsonArrayAdapter].
 *
 * @return A [JsonArrayAdapter] backed by [this].
 */
public fun JsonArray.asKpaList(): JsonArrayAdapter = JsonArrayAdapter(this)
