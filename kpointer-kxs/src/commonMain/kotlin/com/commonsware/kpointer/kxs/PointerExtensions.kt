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

import com.commonsware.kpointer.KPointer
import com.commonsware.kpointer.adapter.get
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Returns the [JsonElement] at the path identified by [pointer], or `null` if a key along the path is absent.
 *
 * Dispatches by concrete subtype: navigates into [JsonObject] and [JsonArray] via the adapter machinery; returns the
 * receiver for the root pointer on a [JsonPrimitive]; throws for any non-root pointer on a [JsonPrimitive] or when the
 * path requires navigating through a primitive.
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The [JsonElement] at the specified path, or `null` if a key along the path is absent.
 * @throws IllegalStateException if an intermediate segment lands on a primitive, or [pointer] is non-root and the
 *   receiver is a [JsonPrimitive].
 */
public operator fun JsonElement.get(pointer: KPointer): JsonElement? =
  when (this) {
    is JsonObject -> asKpaStruct()[pointer]?.toJsonElement()
    is JsonArray -> asKpaList()[pointer]?.toJsonElement()
    is JsonPrimitive -> if (pointer.isRoot) this else error("cannot reference $pointer into a primitive")
  }

/**
 * Returns whether the path identified by [pointer] resolves to a value within this element.
 *
 * Distinguishes "absent" from "present and `JsonNull`": a path whose value is `JsonNull` returns `true`.
 *
 * @param pointer The [KPointer] to test.
 * @return `true` if the path resolves to a value (including [kotlinx.serialization.json.JsonNull]); `false` if any
 *   segment is absent or out of bounds, or if the path attempts to navigate into a primitive.
 */
public operator fun JsonElement.contains(pointer: KPointer): Boolean =
  when (this) {
    is JsonObject -> asKpaStruct()[pointer] != null
    is JsonArray -> runCatching { asKpaList()[pointer] }.getOrNull() != null
    is JsonPrimitive -> pointer.isRoot
  }

/**
 * Returns the [JsonElement] at the path identified by [pointer], or `null` if a key along the path is absent.
 *
 * Equivalent to [get] (the operator form) but available under a non-operator name so a [String] overload can also be
 * exposed without colliding with [Map.get] on [JsonObject].
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The [JsonElement] at the specified path, or `null` if absent.
 */
public fun JsonElement.elementAt(pointer: KPointer): JsonElement? = this[pointer]

/**
 * Parses [path] via [KPointer.from] and returns the [JsonElement] at that path, or `null` if absent.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The [JsonElement] at the specified path, or `null` if absent.
 * @throws IllegalArgumentException if [path] is not a valid pointer string.
 */
public fun JsonElement.elementAt(path: String): JsonElement? = this[KPointer.from(path)]
