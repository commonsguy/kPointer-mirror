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

/**
 * Convenience base class for [KpaList] implementations backed by a [List] of native elements of type [E].
 *
 * Implements [get], [size], and [toList] by delegating to [backingList] and [wrapElement]. Subclasses must provide
 * [factory] and [wrapElement]; everything else is handled here.
 *
 * @param E The native element type stored in the backing list.
 * @param backingList The list of native elements to expose.
 */
public abstract class AbstractKpaList<E>(protected val backingList: List<E>) : KpaList {
  /**
   * Wraps a single native element as a [KpaElement].
   *
   * Called by [get] and [toList] for every element that is retrieved or enumerated.
   *
   * @param element The native element to wrap.
   * @return The [KpaElement] representation of [element].
   */
  protected abstract fun wrapElement(element: E): KpaElement

  /**
   * @param index The zero-based position to retrieve.
   * @return The element at [index] wrapped as a [KpaElement].
   */
  override fun get(index: Int): KpaElement = wrapElement(backingList[index])

  /** The number of elements in [backingList]. */
  override val size: Int
    get() = backingList.size

  /** @return Each element of [backingList] individually wrapped via [wrapElement]. */
  override fun toList(): List<KpaElement> = backingList.map { wrapElement(it) }
}
