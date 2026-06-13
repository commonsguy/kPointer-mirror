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
import com.commonsware.kpointer.adapter.KpaListMutationScope
import com.commonsware.kpointer.adapter.KpaStructMutationScope
import com.commonsware.kpointer.adapter.get
import com.commonsware.kpointer.adapter.mutate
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

/**
 * Returns the [JsonObject] at [pointer], or `null` if the path is absent.
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The [JsonObject] at the specified path, or `null` if absent.
 * @throws IllegalArgumentException if the value at [pointer] exists but is not a [JsonObject] (including
 *   [kotlinx.serialization.json.JsonNull]).
 */
public fun JsonElement.objectAt(pointer: KPointer): JsonObject? = coerceAt(pointer, "JsonObject")

/**
 * Parses [path] via [KPointer.from] and returns the [JsonObject] at that path, or `null` if absent.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The [JsonObject] at the specified path, or `null` if absent.
 * @throws IllegalArgumentException if [path] is not a valid pointer string, or if the value at [path] exists but is not
 *   a [JsonObject].
 */
public fun JsonElement.objectAt(path: String): JsonObject? = objectAt(KPointer.from(path))

/**
 * Returns the [JsonArray] at [pointer], or `null` if the path is absent.
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The [JsonArray] at the specified path, or `null` if absent.
 * @throws IllegalArgumentException if the value at [pointer] exists but is not a [JsonArray] (including
 *   [kotlinx.serialization.json.JsonNull]).
 */
public fun JsonElement.arrayAt(pointer: KPointer): JsonArray? = coerceAt(pointer, "JsonArray")

/**
 * Parses [path] via [KPointer.from] and returns the [JsonArray] at that path, or `null` if absent.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The [JsonArray] at the specified path, or `null` if absent.
 * @throws IllegalArgumentException if [path] is not a valid pointer string, or if the value at [path] exists but is not
 *   a [JsonArray].
 */
public fun JsonElement.arrayAt(path: String): JsonArray? = arrayAt(KPointer.from(path))

/**
 * Returns the [JsonPrimitive] at [pointer], or `null` if the path is absent.
 *
 * Accepts [kotlinx.serialization.json.JsonNull], which is a [JsonPrimitive].
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The [JsonPrimitive] at the specified path, or `null` if absent.
 * @throws IllegalArgumentException if the value at [pointer] exists but is not a [JsonPrimitive].
 */
public fun JsonElement.primitiveAt(pointer: KPointer): JsonPrimitive? = coerceAt(pointer, "JsonPrimitive")

/**
 * Parses [path] via [KPointer.from] and returns the [JsonPrimitive] at that path, or `null` if absent.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The [JsonPrimitive] at the specified path, or `null` if absent.
 * @throws IllegalArgumentException if [path] is not a valid pointer string, or if the value at [path] exists but is not
 *   a [JsonPrimitive].
 */
public fun JsonElement.primitiveAt(path: String): JsonPrimitive? = primitiveAt(KPointer.from(path))

// The inline reified helper that backs the three typed accessors. Centralizes the cast + error message.
private inline fun <reified T : JsonElement> JsonElement.coerceAt(pointer: KPointer, typeName: String): T? {
  val element = this[pointer] ?: return null

  return element as? T
    ?: throw IllegalArgumentException("Element at $pointer is ${element::class.simpleName}, not $typeName")
}

/**
 * Applies pointer-based mutations to this [JsonObject] within [block], returning a new [JsonObject].
 *
 * The original is unchanged; the result is a freshly constructed [JsonObject] that reflects every assignment and
 * removal performed inside the DSL block. See [KpaStructMutationScope] for the available `to` and `remove` operations.
 *
 * @param block A lambda with [KpaStructMutationScope] as receiver.
 * @return A new [JsonObject] with the mutations applied.
 */
public fun JsonObject.mutate(block: KpaStructMutationScope.() -> Unit): JsonObject =
  (asKpaStruct().mutate(block).toJsonElement()) as JsonObject

/**
 * Applies pointer-based mutations to this [JsonArray] within [block], returning a new [JsonArray].
 *
 * The original is unchanged; the result is a freshly constructed [JsonArray] that reflects every assignment and removal
 * performed inside the DSL block. See [KpaListMutationScope] for the available `to` and `remove` operations.
 *
 * @param block A lambda with [KpaListMutationScope] as receiver.
 * @return A new [JsonArray] with the mutations applied.
 */
public fun JsonArray.mutate(block: KpaListMutationScope.() -> Unit): JsonArray =
  (asKpaList().mutate(block).toJsonElement()) as JsonArray
