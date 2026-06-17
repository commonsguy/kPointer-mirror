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
import com.commonsware.kpointer.adapter.get
import com.fleeksoft.ksoup.nodes.Element

/**
 * Wraps this KSoup [Element] (including a KSoup `Document`) as a [KsoupElementAdapter].
 *
 * @return A [KsoupElementAdapter] backed by this element.
 */
public fun Element.asKpaStruct(): KsoupElementAdapter = KsoupElementAdapter(this)

/**
 * Returns the [KpaElement] at the path identified by [pointer], or `null` if a key along the path is absent.
 *
 * The root pointer returns this element as a [KsoupElementAdapter].
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The [KpaElement] at the specified path, or `null` if a key along the path is absent.
 * @throws IllegalStateException if an intermediate segment lands on a primitive.
 */
public fun Element.elementAt(pointer: KPointer): KpaElement? = asKpaStruct()[pointer]

/**
 * Parses [path] via [KPointer.from] and returns the [KpaElement] at that path, or `null` if absent.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The [KpaElement] at the specified path, or `null` if absent.
 * @throws IllegalArgumentException if [path] is not a valid pointer string.
 */
public fun Element.elementAt(path: String): KpaElement? = elementAt(KPointer.from(path))

/**
 * Returns whether the path identified by [pointer] resolves to a value within this element.
 *
 * @param pointer The [KPointer] to test.
 * @return `true` if the path resolves to a value; `false` if any segment is absent.
 */
public operator fun Element.contains(pointer: KPointer): Boolean = asKpaStruct()[pointer] != null
