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

package com.commonsware.kpointer.adapter

/**
 * Common parent of every value type the JSON-Pointer abstraction can address.
 *
 * Sealed so adapter implementors must pick exactly one of [KpaStruct], [KpaList], or [KpaPrimitive].
 */
public sealed interface KpaElement

/**
 * Represents a leaf value (string, number, boolean, or null) in an adapter-neutral way.
 *
 * Typed accessors ([isString], [isBoolean], [isNumber], [isNull], [stringOrNull], [booleanOrNull], [doubleOrNull],
 * [longOrNull]) allow callers to inspect and unwrap the value without depending on a concrete adapter type. Use
 * [renderedString] to obtain a human-readable representation.
 */
public interface KpaPrimitive : KpaElement {
  /** `true` if this primitive holds a JSON string value. */
  public val isString: Boolean

  /** `true` if this primitive holds a JSON boolean value. */
  public val isBoolean: Boolean

  /** `true` if this primitive holds a JSON number value (integer or floating-point, but not boolean). */
  public val isNumber: Boolean

  /** `true` if this primitive represents JSON null. */
  public val isNull: Boolean

  /**
   * The string content if [isString]; `null` otherwise.
   *
   * @return The unquoted string value, or `null` if the primitive is not a string.
   */
  public val stringOrNull: String?

  /**
   * The boolean value if [isBoolean]; `null` otherwise.
   *
   * @return The boolean value, or `null` if the primitive is not a boolean.
   */
  public val booleanOrNull: Boolean?

  /**
   * The numeric value as [Double] if [isNumber]; `null` otherwise.
   *
   * @return The double value, or `null` if the primitive is not a number.
   */
  public val doubleOrNull: Double?

  /**
   * The numeric value as [Long] if [isNumber] and the value is representable as a [Long] without data loss; `null`
   * otherwise.
   *
   * @return The long value, or `null` if the primitive is not a number or has a fractional component.
   */
  public val longOrNull: Long?

  /**
   * Returns a human-readable string form of this primitive's value.
   *
   * For string primitives the unquoted content is returned. For all other types (number, boolean, null) the
   * JSON-literal representation is returned (e.g. `"42"`, `"true"`, `"null"`).
   *
   * @return The rendered string value.
   */
  public fun renderedString(): String
}

/**
 * Factory of [KpaElement] values for a particular backing representation.
 *
 * Consolidates "wrap a typed value into a [KpaPrimitive]" and "rebuild a [RebuildableKpaStruct] / [RebuildableKpaList]
 * from a snapshot" responsibilities for an adapter family. Each adapter family is expected to expose a single factory
 * instance (typically an `object`) that [RebuildableKpaStruct.factory] and [RebuildableKpaList.factory] both reference.
 *
 * The primitive helpers are member extension functions: they are only callable when a [KpaElementFactory] is the
 * dispatch receiver. The mutation DSL achieves that via interface delegation (`: KpaElementFactory by
 * original.factory`); outside the DSL, use `with(factory) { ... }`.
 */
public interface KpaElementFactory {
  /** @return A [KpaPrimitive] wrapping the receiver string. */
  public fun String.toPrimitive(): KpaPrimitive

  /** @return A [KpaPrimitive] wrapping the receiver boolean. */
  public fun Boolean.toPrimitive(): KpaPrimitive

  /** @return A [KpaPrimitive] wrapping the receiver int. */
  public fun Int.toPrimitive(): KpaPrimitive

  /** @return A [KpaPrimitive] wrapping the receiver long. */
  public fun Long.toPrimitive(): KpaPrimitive

  /** @return A [KpaPrimitive] wrapping the receiver float. */
  public fun Float.toPrimitive(): KpaPrimitive

  /** @return A [KpaPrimitive] wrapping the receiver double. */
  public fun Double.toPrimitive(): KpaPrimitive

  /** A pre-built [KpaPrimitive] representing JSON null. */
  public val nullPrimitive: KpaPrimitive

  /**
   * Builds a new [RebuildableKpaStruct] of the factory's adapter family wrapping [map].
   *
   * @param map The key-to-value entries the returned struct should expose.
   * @return A new [RebuildableKpaStruct] from the factory's adapter family.
   */
  public fun withMap(map: Map<String, KpaElement>): RebuildableKpaStruct

  /**
   * Builds a new [RebuildableKpaList] of the factory's adapter family wrapping [list].
   *
   * @param list The values the returned list should expose.
   * @return A new [RebuildableKpaList] from the factory's adapter family.
   */
  public fun withList(list: List<KpaElement>): RebuildableKpaList
}

/**
 * Read-only view of an object-shaped structure addressable by string keys.
 *
 * Read-only adapters (e.g. kpointer-ksoup) implement this interface directly. Adapter families that support mutation
 * implement [RebuildableKpaStruct], which adds the [KpaElementFactory] needed to rebuild after a change.
 */
public interface KpaStruct : KpaElement {
  /**
   * Returns the value associated with [key], or `null` if absent.
   *
   * @param key The key to look up.
   * @return The associated [KpaElement], or `null`.
   */
  public operator fun get(key: String): KpaElement?

  /**
   * Returns whether [key] is present in this struct.
   *
   * @param key The key to test.
   * @return `true` if [key] is present.
   */
  public operator fun contains(key: String): Boolean

  /** The set of keys present in this struct. */
  public val keys: Set<String>

  /**
   * Returns a snapshot of this struct as a plain [Map].
   *
   * @return A snapshot map.
   */
  public fun toMap(): Map<String, KpaElement>
}

/**
 * A [KpaStruct] that can reconstruct itself after mutation via a [KpaElementFactory].
 *
 * Read-only adapters implement plain [KpaStruct]; adapter families that support mutation (e.g. kpointer-kxs,
 * kpointer-yamlkt) implement this interface. The [mutate] extension is available only on [RebuildableKpaStruct]
 * receivers, so mutation cannot accidentally be applied to a read-only adapter.
 */
public interface RebuildableKpaStruct : KpaStruct {
  /** The factory that knows how to produce primitives and rebuild structs/lists in this adapter family. */
  public val factory: KpaElementFactory
}

/**
 * Read-only view of a list-shaped structure addressable by integer indices.
 *
 * Read-only adapters implement this interface directly. Adapter families that support mutation implement
 * [RebuildableKpaList], which adds the [KpaElementFactory] needed to rebuild after a change.
 */
public interface KpaList : KpaElement {
  /**
   * Returns the element at [index]. Throws on out-of-range indices.
   *
   * @param index The zero-based index to read.
   * @return The element at [index].
   */
  public operator fun get(index: Int): KpaElement

  /** The number of elements in this list. */
  public val size: Int

  /**
   * Returns a snapshot of this list as a plain [List].
   *
   * @return A snapshot list.
   */
  public fun toList(): List<KpaElement>
}

/**
 * A [KpaList] that can reconstruct itself after mutation via a [KpaElementFactory].
 *
 * Read-only adapters implement plain [KpaList]; adapter families that support mutation (e.g. kpointer-kxs,
 * kpointer-yamlkt) implement this interface. The [mutate] extension is available only on [RebuildableKpaList]
 * receivers, so mutation cannot accidentally be applied to a read-only adapter.
 */
public interface RebuildableKpaList : KpaList {
  /** The factory that knows how to produce primitives and rebuild structs/lists in this adapter family. */
  public val factory: KpaElementFactory
}
