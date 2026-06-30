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
 * Abstract base class for [KpaPrimitive] implementations that always represent a plain string value.
 *
 * All type predicates except [isString] are hard-wired to `false`; all non-string accessors return `null`. Subclasses
 * need only provide [content] — the string to expose — and [KpaPrimitive] is fully implemented.
 *
 * Typical use: adapter-specific leaf nodes that carry only a string payload (attribute values, text nodes, CSV cells,
 * etc.) extend this class and override [content] to return the appropriate string.
 */
public abstract class StringKpaPrimitive : KpaPrimitive {
  /**
   * The string value exposed through all [KpaPrimitive] accessors.
   *
   * @return The string content of this primitive.
   */
  protected abstract val content: String

  /** Always `true`. */
  final override val isString: Boolean
    get() = true

  /** Always `false`. */
  final override val isBoolean: Boolean
    get() = false

  /** Always `false`. */
  final override val isNumber: Boolean
    get() = false

  /** Always `false`. */
  final override val isNull: Boolean
    get() = false

  /** Returns [content]. */
  final override val stringOrNull: String?
    get() = content

  /** Always `null`. */
  final override val booleanOrNull: Boolean?
    get() = null

  /** Always `null`. */
  final override val doubleOrNull: Double?
    get() = null

  /** Always `null`. */
  final override val longOrNull: Long?
    get() = null

  /**
   * Returns [content].
   *
   * @return The string content of this primitive.
   */
  final override fun renderedString(): String = content
}
