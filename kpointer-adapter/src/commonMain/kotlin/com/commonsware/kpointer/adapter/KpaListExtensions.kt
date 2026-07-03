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
 * @return The [KpaElement] at the specified path, `this` if [pointer] is the root pointer, or `null` if the index is out
 *   of range.
 * @receiver The [KpaList] to traverse.
 */
public operator fun KpaList.get(pointer: KPointer): KpaElement? {
  if (pointer.isRoot) return this

  val (base, remainder) = pointer.pop()
  val index = base.toIntOrNull()?.takeIf { it >= 0 } ?: error("invalid array index $base found in pointer $pointer")

  if (index >= size) return null

  return if (pointer.depth == 1) {
    this[index]
  } else {
    when (val nested = this[index]) {
      is KpaStruct -> nested[remainder]
      is KpaList -> nested[remainder]
      else -> error("cannot reference $pointer into a primitive")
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
        val index = segment.toIntOrNull()?.takeIf { it >= 0 } ?: error("invalid array index: $segment")
        items[index] = element
      }
    }
  } else {
    require(segment != "-") { "'-' is not valid at an intermediate position in pointer" }
    val index = segment.toIntOrNull()?.takeIf { it >= 0 } ?: error("invalid array index: $segment")

    items[index] =
      when (val nested = items[index]) {
        is KpaStruct -> applyToStruct(nested, remainder, element, factory)
        is KpaList -> applyToList(nested, remainder, element, factory)
        else -> error("cannot navigate into primitive at segment '$segment'")
      }
  }

  return factory.withList(items)
}

internal fun removeFromList(list: KpaList, pointer: KPointer, factory: KpaElementFactory): RebuildableKpaList {
  val items = list.toList().toMutableList()
  val (segment, remainder) = pointer.pop()

  if (remainder.isRoot) {
    require(segment != "-") { "'-' is not valid for removal" }
    val index = segment.toIntOrNull()?.takeIf { it >= 0 } ?: error("invalid array index: $segment")
    items.removeAt(index)
  } else {
    require(segment != "-") { "'-' is not valid at an intermediate position in pointer" }
    val index = segment.toIntOrNull()?.takeIf { it >= 0 } ?: error("invalid array index: $segment")

    items[index] =
      when (val nested = items[index]) {
        is KpaStruct -> removeFromStruct(nested, remainder, factory)
        is KpaList -> removeFromList(nested, remainder, factory)
        else -> error("cannot navigate into primitive at segment '$segment'")
      }
  }

  return factory.withList(items)
}
