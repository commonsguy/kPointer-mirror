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

import dev.drewhamilton.poko.Poko
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.toPersistentList
import kotlinx.collections.immutable.toPersistentMap

/**
 * Trivial implementation of [KpaPrimitive] wrapping a plain value.
 *
 * Intended as a reference implementation for testing or for consumers that do not use a specific JSON library.
 *
 * @param value The wrapped value (can be any type, including null).
 */
@Poko
public class SimplePrimitive(public val value: Any?) : KpaPrimitive {
  /** `true` if [value] is a [String]. */
  override val isString: Boolean
    get() = value is String

  /** `true` if [value] is a [Boolean]. */
  override val isBoolean: Boolean
    get() = value is Boolean

  /** `true` if [value] is a [Number] (covers [Int], [Long], [Float], [Double]). */
  override val isNumber: Boolean
    get() = value is Number

  /** `true` if [value] is `null`. */
  override val isNull: Boolean
    get() = value == null

  /** The string [value] if [isString]; `null` otherwise. */
  override val stringOrNull: String?
    get() = value as? String

  /** The boolean [value] if [isBoolean]; `null` otherwise. */
  override val booleanOrNull: Boolean?
    get() = value as? Boolean

  /** The numeric [value] as [Double] if [isNumber]; `null` otherwise. */
  override val doubleOrNull: Double?
    get() = (value as? Number)?.toDouble()

  /**
   * The numeric [value] as [Long] if [value] is [Long] or [Int]; `null` for all other types.
   *
   * On Kotlin/JS, `is Int`, `is Float`, and `is Double` cannot be distinguished in an [Any?] context, so the
   * implementation uses a round-trip check: a [Number] is returned as [Long] only when its [Double] representation
   * equals the [Double] of its truncated [Long] value (i.e. it has no fractional part).
   */
  override val longOrNull: Long?
    get() =
      when (value) {
        is Long -> value
        is Number -> {
          val d = value.toDouble()
          val l = d.toLong()

          if (d == l.toDouble()) l else null
        }
        else -> null
      }

  /** The string [value] for strings; `"null"` for null; `value.toString()` for all other types. */
  override fun renderedString(): String =
    when (value) {
      null -> "null"
      is String -> value
      else -> value.toString()
    }
}

/**
 * Trivial implementation of [KpaElementFactory] creating [SimplePrimitive], [SimpleStruct], and [SimpleList] instances.
 *
 * Intended as a reference implementation for testing or for consumers that do not use a specific JSON library.
 */
public object SimpleElementFactory : KpaElementFactory {
  /** @return A [SimplePrimitive] wrapping [this]. */
  override fun String.toPrimitive(): KpaPrimitive = SimplePrimitive(this)

  /** @return A [SimplePrimitive] wrapping [this]. */
  override fun Boolean.toPrimitive(): KpaPrimitive = SimplePrimitive(this)

  /** @return A [SimplePrimitive] wrapping [this]. */
  override fun Int.toPrimitive(): KpaPrimitive = SimplePrimitive(this)

  /** @return A [SimplePrimitive] wrapping [this]. */
  override fun Long.toPrimitive(): KpaPrimitive = SimplePrimitive(this)

  /** @return A [SimplePrimitive] wrapping [this]. */
  override fun Float.toPrimitive(): KpaPrimitive = SimplePrimitive(this)

  /** @return A [SimplePrimitive] wrapping [this]. */
  override fun Double.toPrimitive(): KpaPrimitive = SimplePrimitive(this)

  /** A [SimplePrimitive] representing null. */
  override val nullPrimitive: KpaPrimitive = SimplePrimitive(null)

  /**
   * Builds a new [SimpleStruct] wrapping a persistent copy of [map].
   *
   * @param map The key-to-value entries the returned struct should expose.
   * @return A new [SimpleStruct].
   */
  override fun withMap(map: Map<String, KpaElement>): RebuildableKpaStruct = SimpleStruct(map.toPersistentMap())

  /**
   * Builds a new [SimpleList] wrapping a persistent copy of [list].
   *
   * @param list The values the returned list should expose.
   * @return A new [SimpleList].
   */
  override fun withList(list: List<KpaElement>): RebuildableKpaList = SimpleList(list.toPersistentList())
}

/**
 * Trivial implementation of [RebuildableKpaStruct] backed by an [ImmutableMap].
 *
 * Intended as a reference implementation for testing or for consumers that do not use a specific JSON library.
 *
 * @param map The key-to-value mapping to expose.
 */
@Poko
public class SimpleStruct(private val map: ImmutableMap<String, KpaElement>) : RebuildableKpaStruct {
  override fun get(key: String): KpaElement? = map[key]

  override fun contains(key: String): Boolean = key in map

  override val keys: Set<String>
    get() = map.keys

  override fun toMap(): Map<String, KpaElement> = map

  override val factory: KpaElementFactory
    get() = SimpleElementFactory
}

/**
 * Trivial implementation of [RebuildableKpaList] backed by an [ImmutableList].
 *
 * Intended as a reference implementation for testing or for consumers that do not use a specific JSON library.
 *
 * @param list The values to expose.
 */
@Poko
public class SimpleList(private val list: ImmutableList<KpaElement>) : RebuildableKpaList {
  override fun get(index: Int): KpaElement = list[index]

  override val size: Int
    get() = list.size

  override fun toList(): List<KpaElement> = list

  override val factory: KpaElementFactory
    get() = SimpleElementFactory
}
