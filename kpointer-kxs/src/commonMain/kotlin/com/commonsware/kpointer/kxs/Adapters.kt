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

import com.commonsware.kpointer.adapter.AbstractKpaList
import com.commonsware.kpointer.adapter.AbstractKpaStructMap
import com.commonsware.kpointer.adapter.BackedKpaElement
import com.commonsware.kpointer.adapter.KpaElement
import com.commonsware.kpointer.adapter.KpaElementFactory
import com.commonsware.kpointer.adapter.KpaList
import com.commonsware.kpointer.adapter.KpaPrimitive
import com.commonsware.kpointer.adapter.KpaStruct
import com.commonsware.kpointer.adapter.RebuildableKpaList
import com.commonsware.kpointer.adapter.RebuildableKpaStruct
import com.commonsware.kpointer.adapter.get
import com.commonsware.kpointer.adapter.requireBacking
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
 * Extends [BackedKpaElement] so the backing element is accessible through the shared interface and can be unwrapped via
 * [com.commonsware.kpointer.adapter.requireBacking]. Concrete adapters also implement one of [KpaStruct], [KpaList], or
 * [KpaPrimitive], which makes them subtypes of [KpaElement] via those interfaces.
 */
public interface JsonElementAdapter : BackedKpaElement<JsonElement>

/**
 * The single [KpaElementFactory] shared by every kxs adapter.
 *
 * Wraps typed primitive values via [JsonPrimitive] constructors and rebuilds [KpaStruct] / [KpaList] instances as
 * [JsonObjectAdapter] / [JsonArrayAdapter] over freshly-built [JsonObject] / [JsonArray] values. Unwraps any incoming
 * [KpaElement] via [toJsonElement].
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
  override fun withMap(map: Map<String, KpaElement>): RebuildableKpaStruct =
    JsonObjectAdapter(JsonObject(map.mapValues { (_, v) -> v.toJsonElement() }))

  /**
   * Builds a new [JsonArrayAdapter] wrapping a fresh [JsonArray] constructed from [list].
   *
   * @param list The values the returned list should expose.
   * @return A new [JsonArrayAdapter].
   */
  override fun withList(list: List<KpaElement>): RebuildableKpaList =
    JsonArrayAdapter(JsonArray(list.map { it.toJsonElement() }))
}

/**
 * Adapter exposing a [JsonObject] as a [RebuildableKpaStruct].
 *
 * Extends [AbstractKpaStructMap] which handles key lookup, containment, and enumeration. Navigation and value mapping
 * are performed through the adapter machinery; [backing] is exposed for callers that need the raw [JsonObject].
 *
 * @param backing The underlying [JsonObject].
 */
public class JsonObjectAdapter(public override val backing: JsonObject) :
  AbstractKpaStructMap<JsonElement>(backing), JsonElementAdapter, RebuildableKpaStruct {

  /** @param element The [JsonElement] value to wrap. @return The element wrapped as a [KpaElement]. */
  override fun wrapElement(element: JsonElement): KpaElement = element.toKpaElement()

  /** Always [JsonElementFactory]. */
  override val factory: KpaElementFactory
    get() = JsonElementFactory
}

/**
 * Adapter exposing a [JsonArray] as a [RebuildableKpaList].
 *
 * Extends [AbstractKpaList] which handles index access, size, and list enumeration. Navigation is performed through the
 * adapter machinery; [backing] is exposed for callers that need the raw [JsonArray].
 *
 * @param backing The underlying [JsonArray].
 */
public class JsonArrayAdapter(public override val backing: JsonArray) :
  AbstractKpaList<JsonElement>(backing), JsonElementAdapter, RebuildableKpaList {

  /** @param element The [JsonElement] element to wrap. @return The element wrapped as a [KpaElement]. */
  override fun wrapElement(element: JsonElement): KpaElement = element.toKpaElement()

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

  /**
   * Returns the unquoted string content for strings; the JSON-literal representation for all other types.
   *
   * @return The rendered string value.
   */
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
public fun KpaElement.toJsonElement(): JsonElement = requireBacking("kxs")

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
