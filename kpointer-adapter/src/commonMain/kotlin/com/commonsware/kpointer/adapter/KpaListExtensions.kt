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

import com.commonsware.kpointer.KPointer

/**
 * Returns the [KpaElement] at the path identified by [pointer], or `null` if the index is out of range — an absent
 * element, consistent with [KpaStruct.get] returning `null` for an absent key.
 *
 * Returns the receiver if [pointer] is the root pointer.
 *
 * Throws [IllegalStateException] if a segment addressing this list is not a non-negative integer, or if an intermediate
 * segment lands on a [KpaPrimitive].
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The [KpaElement] at the specified path, `this` if [pointer] is the root pointer, or `null` if the index is
 *   out of range.
 * @receiver The [KpaList] to traverse.
 */
public operator fun KpaList.get(pointer: KPointer): KpaElement? {
  if (pointer.isRoot) return this

  val (base, remainder) = pointer.pop()
  val index =
    base.toArrayIndexOrNull() ?: throw ResolveListIndexNotInteger("invalid array index $base found in pointer $pointer")

  return when {
    index >= size -> null
    pointer.depth == 1 -> this[index]
    else ->
      when (val nested = this[index]) {
        is KpaStruct -> nested[remainder]
        is KpaList -> nested[remainder]
        else -> throw ResolveThroughPrimitive("cannot reference $pointer into a primitive")
      }
  }
}

internal fun applyToList(
  list: KpaList,
  pointer: KPointer,
  element: KpaElement,
  factory: KpaElementFactory,
): RebuildableKpaList {
  val items = list.toList().toMutableList()
  val (segment, remainder) = pointer.pop()

  if (remainder.isRoot) {
    when {
      segment == "-" -> items.add(element)
      else -> {
        val index = listIndex(segment, items)
        items[index] = element
      }
    }
  } else {
    if (segment == "-") throw MutateAppendTokenMisused("'-' is not valid at an intermediate position in pointer")
    val index = listIndex(segment, items)

    items[index] =
      when (val nested = items[index]) {
        is KpaStruct -> applyToStruct(nested, remainder, element, factory)
        is KpaList -> applyToList(nested, remainder, element, factory)
        else -> throw MutateThroughNonContainer("cannot navigate into primitive at segment '$segment'")
      }
  }

  return factory.withList(items)
}

private fun listIndex(segment: String, items: List<KpaElement>): Int {
  val index = segment.toArrayIndexOrNull() ?: throw MutateListIndexNotInteger("invalid array index: $segment")

  if (index >= items.size) {
    throw MutateListIndexOutOfRange("array index out of range: $index in list of size ${items.size}")
  }

  return index
}

/**
 * Parses this string as an RFC 6902 `array-index` (`"0"`, or an ASCII non-zero digit followed by ASCII digits) and
 * returns the resulting non-negative integer, or `null` if this string does not match that grammar.
 *
 * Unlike [String.toIntOrNull], this rejects leading zeros (`"01"`), non-ASCII digits (e.g. Arabic-Indic), and a leading
 * sign (`"+1"`) — all of which [String.toIntOrNull] otherwise accepts.
 */
private fun String.toArrayIndexOrNull(): Int? {
  val isValidGrammar = isNotEmpty() && all { it in '0'..'9' } && (length == 1 || this[0] != '0')

  return if (isValidGrammar) toIntOrNull() else null
}

internal fun removeFromList(list: KpaList, pointer: KPointer, factory: KpaElementFactory): RebuildableKpaList {
  val items = list.toList().toMutableList()
  val (segment, remainder) = pointer.pop()

  if (segment == "-")
    throw MutateAppendTokenMisused(
      if (remainder.isRoot) "'-' is not valid for removal"
      else "'-' is not valid at an intermediate position in pointer"
    )

  val index = listIndex(segment, items)

  if (remainder.isRoot) {
    items.removeAt(index)
  } else {
    items[index] =
      when (val nested = items[index]) {
        is KpaStruct -> removeFromStruct(nested, remainder, factory)
        is KpaList -> removeFromList(nested, remainder, factory)
        else -> throw MutateThroughNonContainer("cannot navigate into primitive at segment '$segment'")
      }
  }

  return factory.withList(items)
}
