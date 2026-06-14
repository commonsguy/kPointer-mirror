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
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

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

// Backs objectAt, arrayAt, primitiveAt. Centralizes the cast and error message.
private inline fun <reified T : JsonElement> JsonElement.coerceAt(pointer: KPointer, typeName: String): T? {
  val element = this[pointer] ?: return null

  return element as? T
    ?: throw IllegalArgumentException("Element at $pointer is ${element::class.simpleName}, not $typeName")
}
