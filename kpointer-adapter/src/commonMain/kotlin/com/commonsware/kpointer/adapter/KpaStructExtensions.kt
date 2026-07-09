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
 * Returns the [KpaElement] at the path identified by [pointer], or `null` if a key along the path is absent — whether
 * the absent key is the final segment or an intermediate one. Returns the receiver if [pointer] is the root pointer.
 *
 * Throws [IllegalStateException] if an intermediate segment lands on a [KpaPrimitive].
 *
 * @param pointer The [KPointer] identifying the value to retrieve.
 * @return The [KpaElement] at the specified path, or `null` if a key along the path is absent.
 * @receiver The [KpaStruct] to traverse.
 */
public operator fun KpaStruct.get(pointer: KPointer): KpaElement? =
  when {
    pointer.isRoot -> this
    pointer.depth == 1 -> get(pointer[0])
    else -> {
      val (base, remainder) = pointer.pop()

      when (val nested = get(base)) {
        null -> null
        is KpaStruct -> nested[remainder]
        is KpaList -> nested[remainder]
        else -> throw ResolveThroughPrimitive("cannot reference $pointer into a primitive")
      }
    }
  }

internal fun applyToStruct(
  struct: KpaStruct,
  pointer: KPointer,
  element: KpaElement,
  factory: KpaElementFactory,
): KpaStruct {
  val map = struct.toMap().toMutableMap()
  val (key, remainder) = pointer.pop()

  if (remainder.isRoot) {
    map[key] = element
  } else {
    map[key] =
      when (val nested = map[key]) {
        is KpaStruct -> applyToStruct(nested, remainder, element, factory)
        is KpaList -> applyToList(nested, remainder, element, factory)
        else ->
          throw MutateThroughNonContainer(
            "cannot navigate into ${if (nested != null) nested::class.simpleName else "absent key"} at key '$key'"
          )
      }
  }

  return factory.withMap(map)
}

internal fun removeFromStruct(struct: KpaStruct, pointer: KPointer, factory: KpaElementFactory): KpaStruct {
  val map = struct.toMap().toMutableMap()
  val (key, remainder) = pointer.pop()

  if (remainder.isRoot) {
    if (key !in map) throw MutateRemoveAbsent("key '$key' not found in object")
    map.remove(key)
  } else {
    map[key] =
      when (val nested = map[key]) {
        is KpaStruct -> removeFromStruct(nested, remainder, factory)
        is KpaList -> removeFromList(nested, remainder, factory)
        else ->
          throw MutateThroughNonContainer(
            "cannot navigate into ${if (nested != null) nested::class.simpleName else "absent key"} at key '$key'"
          )
      }
  }

  return factory.withMap(map)
}
