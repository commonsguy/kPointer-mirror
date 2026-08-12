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
 * Convenience base class for [KpaStruct] implementations backed by a [Map] with [String] keys and native values of type
 * [E].
 *
 * Implements [get], [contains], [keys], and [toMap] by delegating to [backingMap] and [wrapElement]. Subclasses must
 * provide [factory] and [wrapElement]; everything else is handled here.
 *
 * This base class is only suitable for adapters whose native map type already uses [String] keys. Adapters whose native
 * map has non-string keys (e.g. yamlkt's `YamlMap` keyed by `YamlElement`) must implement [KpaStruct] directly.
 *
 * @param E The native value element type stored in the backing map.
 * @param backingMap The map of string keys to native values to expose.
 */
public abstract class AbstractKpaStructMap<E>(protected val backingMap: Map<String, E>) : KpaStruct {
  /**
   * Wraps a single native map value as a [KpaElement].
   *
   * Called by [get] and [toMap] for every value that is retrieved or enumerated.
   *
   * @param element The native value element to wrap.
   * @return The [KpaElement] representation of [element].
   */
  protected abstract fun wrapElement(element: E): KpaElement

  /**
   * @param key The key to look up.
   * @return The value at [key] wrapped via [wrapElement], or `null` if [key] is absent.
   */
  override fun get(key: String): KpaElement? = backingMap[key]?.let { wrapElement(it) }

  /**
   * @param key The key to check.
   * @return `true` if [key] is present in [backingMap].
   */
  override fun contains(key: String): Boolean = key in backingMap

  /** The set of keys present in the structure. */
  override val keys: Set<String>
    get() = backingMap.keys

  /** @return A snapshot of the structure with each value wrapped via [wrapElement]. */
  override fun toMap(): Map<String, KpaElement> = backingMap.mapValues { (_, v) -> wrapElement(v) }
}
