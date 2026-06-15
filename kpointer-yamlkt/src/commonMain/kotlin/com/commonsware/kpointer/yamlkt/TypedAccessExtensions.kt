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
import net.mamoe.yamlkt.YamlElement
import net.mamoe.yamlkt.YamlList
import net.mamoe.yamlkt.YamlMap
import net.mamoe.yamlkt.YamlPrimitive

/**
 * Returns the [YamlMap] at [pointer], or `null` if the path is absent.
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The [YamlMap] at the specified path, or `null` if absent.
 * @throws IllegalArgumentException if the value at [pointer] exists but is not a [YamlMap] (including
 *   [net.mamoe.yamlkt.YamlNull]).
 */
public fun YamlElement.mapAt(pointer: KPointer): YamlMap? = coerceAt(pointer, "YamlMap")

/**
 * Parses [path] via [KPointer.from] and returns the [YamlMap] at that path, or `null` if absent.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The [YamlMap] at the specified path, or `null` if absent.
 * @throws IllegalArgumentException if [path] is not a valid pointer string, or if the value at [path] exists but is not
 *   a [YamlMap].
 */
public fun YamlElement.mapAt(path: String): YamlMap? = mapAt(KPointer.from(path))

/**
 * Returns the [YamlList] at [pointer], or `null` if the path is absent.
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The [YamlList] at the specified path, or `null` if absent.
 * @throws IllegalArgumentException if the value at [pointer] exists but is not a [YamlList] (including
 *   [net.mamoe.yamlkt.YamlNull]).
 */
public fun YamlElement.listAt(pointer: KPointer): YamlList? = coerceAt(pointer, "YamlList")

/**
 * Parses [path] via [KPointer.from] and returns the [YamlList] at that path, or `null` if absent.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The [YamlList] at the specified path, or `null` if absent.
 * @throws IllegalArgumentException if [path] is not a valid pointer string, or if the value at [path] exists but is not
 *   a [YamlList].
 */
public fun YamlElement.listAt(path: String): YamlList? = listAt(KPointer.from(path))

/**
 * Returns the [YamlPrimitive] at [pointer], or `null` if the path is absent.
 *
 * Accepts [net.mamoe.yamlkt.YamlNull], which is a [YamlPrimitive].
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The [YamlPrimitive] at the specified path, or `null` if absent.
 * @throws IllegalArgumentException if the value at [pointer] exists but is not a [YamlPrimitive].
 */
public fun YamlElement.primitiveAt(pointer: KPointer): YamlPrimitive? = coerceAt(pointer, "YamlPrimitive")

/**
 * Parses [path] via [KPointer.from] and returns the [YamlPrimitive] at that path, or `null` if absent.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The [YamlPrimitive] at the specified path, or `null` if absent.
 * @throws IllegalArgumentException if [path] is not a valid pointer string, or if the value at [path] exists but is not
 *   a [YamlPrimitive].
 */
public fun YamlElement.primitiveAt(path: String): YamlPrimitive? = primitiveAt(KPointer.from(path))

// Backs mapAt, listAt, primitiveAt. Centralizes the cast and error message.
private inline fun <reified T : YamlElement> YamlElement.coerceAt(pointer: KPointer, typeName: String): T? {
  val element = elementAt(pointer) ?: return null

  return element as? T
    ?: throw IllegalArgumentException("Element at $pointer is ${element::class.simpleName}, not $typeName")
}
