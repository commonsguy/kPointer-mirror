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
 * Marker interface representing a leaf value (string, number, boolean, null, etc.).
 *
 * Reads of typed contents are done via the implementing adapter's concrete type — the abstraction itself exposes no
 * typed accessors.
 */
public interface KpaPrimitive : KpaElement

/**
 * Factory of [KpaElement] values for a particular backing representation.
 *
 * Consolidates "wrap a typed value into a [KpaPrimitive]" and "rebuild a [KpaStruct] / [KpaList] from a snapshot"
 * responsibilities for an adapter family. Each adapter family is expected to expose a single factory instance
 * (typically an `object`) that [KpaStruct.factory] and [KpaList.factory] both reference.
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
   * Builds a new [KpaStruct] of the factory's adapter family wrapping [map].
   *
   * @param map The key-to-value entries the returned struct should expose.
   * @return A new [KpaStruct] from the factory's adapter family.
   */
  public fun withMap(map: Map<String, KpaElement>): KpaStruct

  /**
   * Builds a new [KpaList] of the factory's adapter family wrapping [list].
   *
   * @param list The values the returned list should expose.
   * @return A new [KpaList] from the factory's adapter family.
   */
  public fun withList(list: List<KpaElement>): KpaList
}

/**
 * Read-only view of an object-shaped structure addressable by string keys.
 *
 * Implementations must be able to materialize themselves into a [Map] snapshot and expose a [KpaElementFactory] that
 * knows how to rebuild a fresh instance from that snapshot.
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

  /** The factory that knows how to produce primitives and rebuild structs/lists in this adapter family. */
  public val factory: KpaElementFactory
}

/** Read-only view of a list-shaped structure addressable by integer indices. */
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

  /** The factory that knows how to produce primitives and rebuild structs/lists in this adapter family. */
  public val factory: KpaElementFactory
}
