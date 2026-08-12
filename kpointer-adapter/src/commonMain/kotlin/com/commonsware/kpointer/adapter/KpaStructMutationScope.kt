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
 * DSL scope for applying pointer-based mutations to a [KpaStruct].
 *
 * Instances are created internally by [RebuildableKpaStruct.mutate]. Use the [to] infix functions to specify mutations,
 * and [remove] to delete entries.
 *
 * Delegates to [KpaElementFactory] from the original struct so that [toPrimitive] extensions are available directly
 * inside the lambda.
 */
@KpaMutationDsl
@Suppress("detekt:TooManyFunctions")
public class KpaStructMutationScope internal constructor(private val original: RebuildableKpaStruct) :
  KpaElementFactory by original.factory {
  private var current: KpaStruct = original

  private fun set(pointer: KPointer, element: KpaElement) {
    if (pointer.isRoot) throw MutateRoot("cannot apply a mutation to the root pointer")
    current = applyToStruct(current, pointer, element, original.factory)
  }

  /**
   * Removes the element at [path].
   *
   * @param path A pointer string.
   */
  public fun remove(path: String): Unit = remove(KPointer.from(path))

  /**
   * Removes the element at [pointer].
   *
   * @param pointer The [KPointer] to the element to remove.
   */
  public fun remove(pointer: KPointer) {
    if (pointer.isRoot) throw MutateRoot("cannot remove the root element")
    current = removeFromStruct(current, pointer, original.factory)
  }

  internal fun build(): RebuildableKpaStruct = original.factory.withMap(current.toMap())

  // String.to(...) overloads — parse the pointer string, then delegate to KPointer.to(...)
  /**
   * Sets the value at the pointer path [this] to [value].
   *
   * @param value The new string value.
   */
  public infix fun String.to(value: String): Unit = KPointer.from(this) to value

  /**
   * Sets the value at the pointer path [this] to [value].
   *
   * @param value The new boolean value.
   */
  public infix fun String.to(value: Boolean): Unit = KPointer.from(this) to value

  /**
   * Sets the value at the pointer path [this] to [value].
   *
   * @param value The new int value.
   */
  public infix fun String.to(value: Int): Unit = KPointer.from(this) to value

  /**
   * Sets the value at the pointer path [this] to [value].
   *
   * @param value The new long value.
   */
  public infix fun String.to(value: Long): Unit = KPointer.from(this) to value

  /**
   * Sets the value at the pointer path [this] to [value].
   *
   * @param value The new float value.
   */
  public infix fun String.to(value: Float): Unit = KPointer.from(this) to value

  /**
   * Sets the value at the pointer path [this] to [value].
   *
   * @param value The new double value.
   */
  public infix fun String.to(value: Double): Unit = KPointer.from(this) to value

  /**
   * Sets the value at the pointer path [this] to null.
   *
   * @param value Must be `null`.
   */
  public infix fun String.to(value: Nothing?): Unit = KPointer.from(this) to value

  /**
   * Sets the value at the pointer path [this] to [value].
   *
   * @param value The new element.
   */
  public infix fun String.to(value: KpaElement): Unit = KPointer.from(this) to value

  // KPointer.to(...) overloads — produce primitives via KpaElementFactory delegation
  /**
   * Sets the value at [this] pointer to [value].
   *
   * @param value The new string value.
   */
  public infix fun KPointer.to(value: String): Unit = set(this, value.toPrimitive())

  /**
   * Sets the value at [this] pointer to [value].
   *
   * @param value The new boolean value.
   */
  public infix fun KPointer.to(value: Boolean): Unit = set(this, value.toPrimitive())

  /**
   * Sets the value at [this] pointer to [value].
   *
   * @param value The new int value.
   */
  public infix fun KPointer.to(value: Int): Unit = set(this, value.toPrimitive())

  /**
   * Sets the value at [this] pointer to [value].
   *
   * @param value The new long value.
   */
  public infix fun KPointer.to(value: Long): Unit = set(this, value.toPrimitive())

  /**
   * Sets the value at [this] pointer to [value].
   *
   * @param value The new float value.
   */
  public infix fun KPointer.to(value: Float): Unit = set(this, value.toPrimitive())

  /**
   * Sets the value at [this] pointer to [value].
   *
   * @param value The new double value.
   */
  public infix fun KPointer.to(value: Double): Unit = set(this, value.toPrimitive())

  /**
   * Sets the value at [this] pointer to null.
   *
   * @param value Must be `null`.
   */
  @Suppress("detekt:UnusedParameter") public infix fun KPointer.to(value: Nothing?): Unit = set(this, nullPrimitive)

  /**
   * Sets the value at [this] pointer to [value].
   *
   * @param value The new element.
   */
  public infix fun KPointer.to(value: KpaElement): Unit = set(this, value)
}

/**
 * Creates a new [KpaStruct] by applying pointer-based mutations within [block].
 *
 * @param block A lambda with [KpaStructMutationScope] as receiver.
 * @return A new [KpaStruct] of the same concrete type as the receiver.
 * @receiver The [RebuildableKpaStruct] to copy and mutate.
 */
public fun RebuildableKpaStruct.mutate(block: KpaStructMutationScope.() -> Unit): RebuildableKpaStruct {
  val scope = KpaStructMutationScope(this)
  scope.block()
  return scope.build()
}
