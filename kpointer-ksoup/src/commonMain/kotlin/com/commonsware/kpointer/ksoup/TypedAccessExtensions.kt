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

import com.commonsware.kpointer.KPointer
import com.commonsware.kpointer.adapter.KpaElement
import com.commonsware.kpointer.adapter.KpaList
import com.commonsware.kpointer.adapter.KpaPrimitive
import com.commonsware.kpointer.adapter.KpaStruct
import com.fleeksoft.ksoup.nodes.Element

/**
 * Returns the [KpaStruct] at [pointer], or `null` if the path is absent.
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The [KpaStruct] at the specified path, or `null` if absent.
 * @throws IllegalArgumentException if the value at [pointer] exists but is not a [KpaStruct].
 */
public fun Element.structAt(pointer: KPointer): KpaStruct? = coerceAt(pointer, "KpaStruct")

/**
 * Parses [path] via [KPointer.from] and returns the [KpaStruct] at that path, or `null` if absent.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The [KpaStruct] at the specified path, or `null` if absent.
 * @throws IllegalArgumentException if [path] is not a valid pointer string, or if the value exists but is not a
 *   [KpaStruct].
 */
public fun Element.structAt(path: String): KpaStruct? = structAt(KPointer.from(path))

/**
 * Returns the [KpaList] at [pointer], or `null` if the path is absent.
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The [KpaList] at the specified path, or `null` if absent.
 * @throws IllegalArgumentException if the value at [pointer] exists but is not a [KpaList].
 */
public fun Element.listAt(pointer: KPointer): KpaList? = coerceAt(pointer, "KpaList")

/**
 * Parses [path] via [KPointer.from] and returns the [KpaList] at that path, or `null` if absent.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The [KpaList] at the specified path, or `null` if absent.
 * @throws IllegalArgumentException if [path] is not a valid pointer string, or if the value exists but is not a
 *   [KpaList].
 */
public fun Element.listAt(path: String): KpaList? = listAt(KPointer.from(path))

/**
 * Returns the [KpaPrimitive] at [pointer], or `null` if the path is absent.
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The [KpaPrimitive] at the specified path, or `null` if absent.
 * @throws IllegalArgumentException if the value at [pointer] exists but is not a [KpaPrimitive].
 */
public fun Element.primitiveAt(pointer: KPointer): KpaPrimitive? = coerceAt(pointer, "KpaPrimitive")

/**
 * Parses [path] via [KPointer.from] and returns the [KpaPrimitive] at that path, or `null` if absent.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The [KpaPrimitive] at the specified path, or `null` if absent.
 * @throws IllegalArgumentException if [path] is not a valid pointer string, or if the value exists but is not a
 *   [KpaPrimitive].
 */
public fun Element.primitiveAt(path: String): KpaPrimitive? = primitiveAt(KPointer.from(path))

/**
 * Returns the native KSoup [Element] at [pointer] when the path resolves to a single element, or `null` otherwise.
 *
 * Returns `null` for repeated-tag lists, attribute (primitive) paths, and absent paths.
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The native [Element] at the specified path, or `null`.
 */
public fun Element.elementNodeAt(pointer: KPointer): Element? = (elementAt(pointer) as? KsoupElementAdapter)?.backing

/**
 * Parses [path] via [KPointer.from] and returns the native KSoup [Element] at that path, or `null`.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The native [Element] at the specified path, or `null`.
 * @throws IllegalArgumentException if [path] is not a valid pointer string.
 */
public fun Element.elementNodeAt(path: String): Element? = elementNodeAt(KPointer.from(path))

/**
 * Returns the native attribute value at [pointer] when the path resolves to an attribute, or `null` otherwise.
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The attribute value at the specified path, or `null` if the path does not resolve to an attribute.
 */
public fun Element.attributeAt(pointer: KPointer): String? =
  (elementAt(pointer) as? KsoupAttributeAdapter)?.let { it.backing.value }

/**
 * Parses [path] via [KPointer.from] and returns the native attribute value at that path, or `null`.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The attribute value at the specified path, or `null` if the path does not resolve to an attribute.
 * @throws IllegalArgumentException if [path] is not a valid pointer string.
 */
public fun Element.attributeAt(path: String): String? = attributeAt(KPointer.from(path))

// Backs structAt, listAt, primitiveAt. Centralizes the cast and error message.
private inline fun <reified T : KpaElement> Element.coerceAt(pointer: KPointer, typeName: String): T? {
  val element = elementAt(pointer) ?: return null

  return element as? T
    ?: throw IllegalArgumentException("Element at $pointer is ${element::class.simpleName}, not $typeName")
}
