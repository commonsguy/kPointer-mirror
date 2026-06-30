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

@file:Suppress("LibraryEntitiesShouldNotBePublic", "TooManyFunctions")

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

/**
 * Returns the `ownText()` of the single element at [pointer], or `null` if the path does not resolve to a single
 * element.
 *
 * @param pointer The [KPointer] identifying the element.
 * @return The element's own text (direct text nodes only), or `null`.
 */
public fun Element.ownTextAt(pointer: KPointer): String? = elementNodeAt(pointer)?.ownText()

/**
 * Parses [path] via [KPointer.from] and returns the `ownText()` of the single element at that path, or `null`.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The element's own text (direct text nodes only), or `null`.
 * @throws IllegalArgumentException if [path] is not a valid pointer string.
 */
public fun Element.ownTextAt(path: String): String? = ownTextAt(KPointer.from(path))

/**
 * Returns the normalized `text()` of the single element at [pointer], or `null` if the path does not resolve to a
 * single element.
 *
 * @param pointer The [KPointer] identifying the element.
 * @return The element's combined, whitespace-normalized text, or `null`.
 */
public fun Element.textAt(pointer: KPointer): String? = elementNodeAt(pointer)?.text()

/**
 * Parses [path] via [KPointer.from] and returns the normalized `text()` of the single element at that path, or `null`.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The element's combined, whitespace-normalized text, or `null`.
 * @throws IllegalArgumentException if [path] is not a valid pointer string.
 */
public fun Element.textAt(path: String): String? = textAt(KPointer.from(path))

/**
 * Returns the `wholeText()` of the single element at [pointer], or `null` if the path does not resolve to a single
 * element.
 *
 * @param pointer The [KPointer] identifying the element.
 * @return The element's original, un-normalized combined text, or `null`.
 */
public fun Element.wholeTextAt(pointer: KPointer): String? = elementNodeAt(pointer)?.wholeText()

/**
 * Parses [path] via [KPointer.from] and returns the `wholeText()` of the single element at that path, or `null`.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The element's original, un-normalized combined text, or `null`.
 * @throws IllegalArgumentException if [path] is not a valid pointer string.
 */
public fun Element.wholeTextAt(path: String): String? = wholeTextAt(KPointer.from(path))

/**
 * Returns the `wholeOwnText()` of the single element at [pointer], or `null` if the path does not resolve to a single
 * element.
 *
 * @param pointer The [KPointer] identifying the element.
 * @return The element's original, un-normalized own text (direct text nodes only), or `null`.
 */
public fun Element.wholeOwnTextAt(pointer: KPointer): String? = elementNodeAt(pointer)?.wholeOwnText()

/**
 * Parses [path] via [KPointer.from] and returns the `wholeOwnText()` of the single element at that path, or `null`.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The element's original, un-normalized own text (direct text nodes only), or `null`.
 * @throws IllegalArgumentException if [path] is not a valid pointer string.
 */
public fun Element.wholeOwnTextAt(path: String): String? = wholeOwnTextAt(KPointer.from(path))

/**
 * Returns the inner `html()` of the single element at [pointer], or `null` if the path does not resolve to a single
 * element.
 *
 * @param pointer The [KPointer] identifying the element.
 * @return The element's serialized inner markup, or `null`.
 */
public fun Element.htmlAt(pointer: KPointer): String? = elementNodeAt(pointer)?.html()

/**
 * Parses [path] via [KPointer.from] and returns the inner `html()` of the single element at that path, or `null`.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The element's serialized inner markup, or `null`.
 * @throws IllegalArgumentException if [path] is not a valid pointer string.
 */
public fun Element.htmlAt(path: String): String? = htmlAt(KPointer.from(path))

/**
 * Returns the `outerHtml()` of the single element at [pointer], or `null` if the path does not resolve to a single
 * element.
 *
 * Unlike [htmlAt], which returns only the element's inner markup, this includes the element's own opening and closing
 * tags.
 *
 * @param pointer The [KPointer] identifying the element.
 * @return The element's serialized outer markup, or `null`.
 */
public fun Element.outerHtmlAt(pointer: KPointer): String? = elementNodeAt(pointer)?.outerHtml()

/**
 * Parses [path] via [KPointer.from] and returns the `outerHtml()` of the single element at that path, or `null`.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The element's serialized outer markup, or `null`.
 * @throws IllegalArgumentException if [path] is not a valid pointer string.
 */
public fun Element.outerHtmlAt(path: String): String? = outerHtmlAt(KPointer.from(path))

// Backs structAt, listAt, primitiveAt. Centralizes the cast and error message.
private inline fun <reified T : KpaElement> Element.coerceAt(pointer: KPointer, typeName: String): T? {
  val element = elementAt(pointer) ?: return null

  return element as? T
    ?: throw IllegalArgumentException("Element at $pointer is ${element::class.simpleName}, not $typeName")
}
