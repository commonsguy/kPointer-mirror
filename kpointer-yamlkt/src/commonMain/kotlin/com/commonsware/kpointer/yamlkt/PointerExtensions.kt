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

import com.commonsware.kpointer.KPointer
import com.commonsware.kpointer.adapter.get
import net.mamoe.yamlkt.YamlElement
import net.mamoe.yamlkt.YamlList
import net.mamoe.yamlkt.YamlMap
import net.mamoe.yamlkt.YamlPrimitive

/**
 * Returns the [YamlElement] at the path identified by [pointer], or `null` if a key along the path is absent.
 *
 * Dispatches by concrete subtype: navigates into [YamlMap] and [YamlList] via the adapter machinery; returns the
 * receiver for the root pointer on a [YamlPrimitive]; throws for any non-root pointer on a [YamlPrimitive] or when the
 * path requires navigating through a primitive.
 *
 * No `operator fun get(KPointer)` is provided because [YamlMap] declares `operator fun get(key: Any?): YamlElement?`
 * directly, which would shadow any such extension and silently return `null` for a [KPointer] argument. Pointer-based
 * access goes through [elementAt] (and the typed variants [mapAt], [listAt], [primitiveAt]) instead.
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The [YamlElement] at the specified path, or `null` if a key along the path is absent.
 * @throws IllegalStateException if an intermediate segment lands on a primitive, or [pointer] is non-root and the
 *   receiver is a [YamlPrimitive].
 */
public fun YamlElement.elementAt(pointer: KPointer): YamlElement? =
  when (this) {
    is YamlMap -> asKpaStruct()[pointer]?.toYamlElement()
    is YamlList -> asKpaList()[pointer]?.toYamlElement()
    is YamlPrimitive -> if (pointer.isRoot) this else error("cannot reference $pointer into a primitive")
  }

/**
 * Parses [path] via [KPointer.from] and returns the [YamlElement] at that path, or `null` if absent.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The [YamlElement] at the specified path, or `null` if absent.
 * @throws IllegalArgumentException if [path] is not a valid pointer string.
 */
public fun YamlElement.elementAt(path: String): YamlElement? = elementAt(KPointer.from(path))

/**
 * Returns whether the path identified by [pointer] resolves to a value within this element.
 *
 * Distinguishes "absent" from "present and [net.mamoe.yamlkt.YamlNull]": a path whose value is
 * [net.mamoe.yamlkt.YamlNull] returns `true`.
 *
 * @param pointer The [KPointer] to test.
 * @return `true` if the path resolves to a value (including [net.mamoe.yamlkt.YamlNull]); `false` if any segment is
 *   absent or out of bounds, or if the path attempts to navigate into a primitive.
 */
public operator fun YamlElement.contains(pointer: KPointer): Boolean =
  when (this) {
    is YamlMap -> asKpaStruct()[pointer] != null
    is YamlList -> runCatching { asKpaList()[pointer] }.getOrNull() != null
    is YamlPrimitive -> pointer.isRoot
  }
