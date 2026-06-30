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

package com.commonsware.kpointer.adapter

import com.commonsware.kpointer.KPointer

/**
 * Returns the string value at [pointer], or `null` if the path is absent or the value is not a string primitive.
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The string value at the specified path, or `null`.
 * @receiver The [KpaStruct] to traverse.
 */
public fun KpaStruct.stringAt(pointer: KPointer): String? = (this[pointer] as? KpaPrimitive)?.stringOrNull

/**
 * Parses [path] via [KPointer.from] and returns the string value at that path, or `null` if absent or not a string.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The string value at the specified path, or `null`.
 * @receiver The [KpaStruct] to traverse.
 * @throws IllegalArgumentException if [path] is not a valid pointer string.
 */
public fun KpaStruct.stringAt(path: String): String? = stringAt(KPointer.from(path))

/**
 * Returns the boolean value at [pointer], or `null` if the path is absent or the value is not a boolean primitive.
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The boolean value at the specified path, or `null`.
 * @receiver The [KpaStruct] to traverse.
 */
public fun KpaStruct.booleanAt(pointer: KPointer): Boolean? = (this[pointer] as? KpaPrimitive)?.booleanOrNull

/**
 * Parses [path] via [KPointer.from] and returns the boolean value at that path, or `null` if absent or not a boolean.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The boolean value at the specified path, or `null`.
 * @receiver The [KpaStruct] to traverse.
 * @throws IllegalArgumentException if [path] is not a valid pointer string.
 */
public fun KpaStruct.booleanAt(path: String): Boolean? = booleanAt(KPointer.from(path))

/**
 * Returns the numeric value as [Long] at [pointer], or `null` if the path is absent, the value is not a numeric
 * primitive, or the value has a fractional component.
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The long value at the specified path, or `null`.
 * @receiver The [KpaStruct] to traverse.
 */
public fun KpaStruct.longAt(pointer: KPointer): Long? = (this[pointer] as? KpaPrimitive)?.longOrNull

/**
 * Parses [path] via [KPointer.from] and returns the numeric value as [Long] at that path, or `null` if absent, not
 * numeric, or has a fractional component.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The long value at the specified path, or `null`.
 * @receiver The [KpaStruct] to traverse.
 * @throws IllegalArgumentException if [path] is not a valid pointer string.
 */
public fun KpaStruct.longAt(path: String): Long? = longAt(KPointer.from(path))

/**
 * Returns the numeric value as [Double] at [pointer], or `null` if the path is absent or the value is not a numeric
 * primitive.
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The double value at the specified path, or `null`.
 * @receiver The [KpaStruct] to traverse.
 */
public fun KpaStruct.doubleAt(pointer: KPointer): Double? = (this[pointer] as? KpaPrimitive)?.doubleOrNull

/**
 * Parses [path] via [KPointer.from] and returns the numeric value as [Double] at that path, or `null` if absent or not
 * numeric.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The double value at the specified path, or `null`.
 * @receiver The [KpaStruct] to traverse.
 * @throws IllegalArgumentException if [path] is not a valid pointer string.
 */
public fun KpaStruct.doubleAt(path: String): Double? = doubleAt(KPointer.from(path))

/**
 * Returns the [KpaPrimitive] at [pointer], or `null` if the path is absent or the value is not a primitive.
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The [KpaPrimitive] at the specified path, or `null`.
 * @receiver The [KpaStruct] to traverse.
 */
public fun KpaStruct.primitiveAt(pointer: KPointer): KpaPrimitive? = this[pointer] as? KpaPrimitive

/**
 * Parses [path] via [KPointer.from] and returns the [KpaPrimitive] at that path, or `null` if absent or not a
 * primitive.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The [KpaPrimitive] at the specified path, or `null`.
 * @receiver The [KpaStruct] to traverse.
 * @throws IllegalArgumentException if [path] is not a valid pointer string.
 */
public fun KpaStruct.primitiveAt(path: String): KpaPrimitive? = primitiveAt(KPointer.from(path))

/**
 * Returns the [KpaStruct] at [pointer], or `null` if the path is absent or the value is not a struct.
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The [KpaStruct] at the specified path, or `null`.
 * @receiver The [KpaStruct] to traverse.
 */
public fun KpaStruct.structAt(pointer: KPointer): KpaStruct? = this[pointer] as? KpaStruct

/**
 * Parses [path] via [KPointer.from] and returns the [KpaStruct] at that path, or `null` if absent or not a struct.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The [KpaStruct] at the specified path, or `null`.
 * @receiver The [KpaStruct] to traverse.
 * @throws IllegalArgumentException if [path] is not a valid pointer string.
 */
public fun KpaStruct.structAt(path: String): KpaStruct? = structAt(KPointer.from(path))

/**
 * Returns the [KpaList] at [pointer], or `null` if the path is absent or the value is not a list.
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The [KpaList] at the specified path, or `null`.
 * @receiver The [KpaStruct] to traverse.
 */
public fun KpaStruct.listAt(pointer: KPointer): KpaList? = this[pointer] as? KpaList

/**
 * Parses [path] via [KPointer.from] and returns the [KpaList] at that path, or `null` if absent or not a list.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The [KpaList] at the specified path, or `null`.
 * @receiver The [KpaStruct] to traverse.
 * @throws IllegalArgumentException if [path] is not a valid pointer string.
 */
public fun KpaStruct.listAt(path: String): KpaList? = listAt(KPointer.from(path))

/**
 * Returns the string value at [pointer], or `null` if the path is absent or the value is not a string primitive.
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The string value at the specified path, or `null`.
 * @receiver The [KpaList] to traverse.
 * @throws IndexOutOfBoundsException if the pointer references an out-of-range list index.
 * @throws IllegalStateException if an intermediate segment lands on a [KpaPrimitive].
 */
public fun KpaList.stringAt(pointer: KPointer): String? = (this[pointer] as? KpaPrimitive)?.stringOrNull

/**
 * Parses [path] via [KPointer.from] and returns the string value at that path, or `null` if absent or not a string.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The string value at the specified path, or `null`.
 * @receiver The [KpaList] to traverse.
 * @throws IllegalArgumentException if [path] is not a valid pointer string.
 * @throws IndexOutOfBoundsException if the pointer references an out-of-range list index.
 * @throws IllegalStateException if an intermediate segment lands on a [KpaPrimitive].
 */
public fun KpaList.stringAt(path: String): String? = stringAt(KPointer.from(path))

/**
 * Returns the boolean value at [pointer], or `null` if the path is absent or the value is not a boolean primitive.
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The boolean value at the specified path, or `null`.
 * @receiver The [KpaList] to traverse.
 * @throws IndexOutOfBoundsException if the pointer references an out-of-range list index.
 * @throws IllegalStateException if an intermediate segment lands on a [KpaPrimitive].
 */
public fun KpaList.booleanAt(pointer: KPointer): Boolean? = (this[pointer] as? KpaPrimitive)?.booleanOrNull

/**
 * Parses [path] via [KPointer.from] and returns the boolean value at that path, or `null` if absent or not a boolean.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The boolean value at the specified path, or `null`.
 * @receiver The [KpaList] to traverse.
 * @throws IllegalArgumentException if [path] is not a valid pointer string.
 * @throws IndexOutOfBoundsException if the pointer references an out-of-range list index.
 * @throws IllegalStateException if an intermediate segment lands on a [KpaPrimitive].
 */
public fun KpaList.booleanAt(path: String): Boolean? = booleanAt(KPointer.from(path))

/**
 * Returns the numeric value as [Long] at [pointer], or `null` if the path is absent, the value is not a numeric
 * primitive, or the value has a fractional component.
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The long value at the specified path, or `null`.
 * @receiver The [KpaList] to traverse.
 * @throws IndexOutOfBoundsException if the pointer references an out-of-range list index.
 * @throws IllegalStateException if an intermediate segment lands on a [KpaPrimitive].
 */
public fun KpaList.longAt(pointer: KPointer): Long? = (this[pointer] as? KpaPrimitive)?.longOrNull

/**
 * Parses [path] via [KPointer.from] and returns the numeric value as [Long] at that path, or `null` if absent, not
 * numeric, or has a fractional component.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The long value at the specified path, or `null`.
 * @receiver The [KpaList] to traverse.
 * @throws IllegalArgumentException if [path] is not a valid pointer string.
 * @throws IndexOutOfBoundsException if the pointer references an out-of-range list index.
 * @throws IllegalStateException if an intermediate segment lands on a [KpaPrimitive].
 */
public fun KpaList.longAt(path: String): Long? = longAt(KPointer.from(path))

/**
 * Returns the numeric value as [Double] at [pointer], or `null` if the path is absent or the value is not a numeric
 * primitive.
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The double value at the specified path, or `null`.
 * @receiver The [KpaList] to traverse.
 * @throws IndexOutOfBoundsException if the pointer references an out-of-range list index.
 * @throws IllegalStateException if an intermediate segment lands on a [KpaPrimitive].
 */
public fun KpaList.doubleAt(pointer: KPointer): Double? = (this[pointer] as? KpaPrimitive)?.doubleOrNull

/**
 * Parses [path] via [KPointer.from] and returns the numeric value as [Double] at that path, or `null` if absent or not
 * numeric.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The double value at the specified path, or `null`.
 * @receiver The [KpaList] to traverse.
 * @throws IllegalArgumentException if [path] is not a valid pointer string.
 * @throws IndexOutOfBoundsException if the pointer references an out-of-range list index.
 * @throws IllegalStateException if an intermediate segment lands on a [KpaPrimitive].
 */
public fun KpaList.doubleAt(path: String): Double? = doubleAt(KPointer.from(path))

/**
 * Returns the [KpaPrimitive] at [pointer], or `null` if the path is absent or the value is not a primitive.
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The [KpaPrimitive] at the specified path, or `null`.
 * @receiver The [KpaList] to traverse.
 * @throws IndexOutOfBoundsException if the pointer references an out-of-range list index.
 * @throws IllegalStateException if an intermediate segment lands on a [KpaPrimitive].
 */
public fun KpaList.primitiveAt(pointer: KPointer): KpaPrimitive? = this[pointer] as? KpaPrimitive

/**
 * Parses [path] via [KPointer.from] and returns the [KpaPrimitive] at that path, or `null` if absent or not a
 * primitive.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The [KpaPrimitive] at the specified path, or `null`.
 * @receiver The [KpaList] to traverse.
 * @throws IllegalArgumentException if [path] is not a valid pointer string.
 * @throws IndexOutOfBoundsException if the pointer references an out-of-range list index.
 * @throws IllegalStateException if an intermediate segment lands on a [KpaPrimitive].
 */
public fun KpaList.primitiveAt(path: String): KpaPrimitive? = primitiveAt(KPointer.from(path))

/**
 * Returns the [KpaStruct] at [pointer], or `null` if the path is absent or the value is not a struct.
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The [KpaStruct] at the specified path, or `null`.
 * @receiver The [KpaList] to traverse.
 * @throws IndexOutOfBoundsException if the pointer references an out-of-range list index.
 * @throws IllegalStateException if an intermediate segment lands on a [KpaPrimitive].
 */
public fun KpaList.structAt(pointer: KPointer): KpaStruct? = this[pointer] as? KpaStruct

/**
 * Parses [path] via [KPointer.from] and returns the [KpaStruct] at that path, or `null` if absent or not a struct.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The [KpaStruct] at the specified path, or `null`.
 * @receiver The [KpaList] to traverse.
 * @throws IllegalArgumentException if [path] is not a valid pointer string.
 * @throws IndexOutOfBoundsException if the pointer references an out-of-range list index.
 * @throws IllegalStateException if an intermediate segment lands on a [KpaPrimitive].
 */
public fun KpaList.structAt(path: String): KpaStruct? = structAt(KPointer.from(path))

/**
 * Returns the [KpaList] at [pointer], or `null` if the path is absent or the value is not a list.
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The [KpaList] at the specified path, or `null`.
 * @receiver The [KpaList] to traverse.
 * @throws IndexOutOfBoundsException if the pointer references an out-of-range list index.
 * @throws IllegalStateException if an intermediate segment lands on a [KpaPrimitive].
 */
public fun KpaList.listAt(pointer: KPointer): KpaList? = this[pointer] as? KpaList

/**
 * Parses [path] via [KPointer.from] and returns the [KpaList] at that path, or `null` if absent or not a list.
 *
 * @param path A pointer string (RFC 6901, fragment, or dot-notation, dispatched by prefix).
 * @return The [KpaList] at the specified path, or `null`.
 * @receiver The [KpaList] to traverse.
 * @throws IllegalArgumentException if [path] is not a valid pointer string.
 * @throws IndexOutOfBoundsException if the pointer references an out-of-range list index.
 * @throws IllegalStateException if an intermediate segment lands on a [KpaPrimitive].
 */
public fun KpaList.listAt(path: String): KpaList? = listAt(KPointer.from(path))
