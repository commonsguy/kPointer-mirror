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
 * Marker interface for [KpaElement] adapters that wrap a native backing element of type [B].
 *
 * Adapter families that use a sealed native element hierarchy (e.g. `JsonElement`, `YamlElement`) declare a
 * family-specific interface that extends this one and narrows [B] to the root of that hierarchy. The [requireBacking]
 * helper then provides a concise, single-expression body for adapter-family `toXxxElement()` extension functions.
 *
 * @param B The type of the native backing element. Must be non-null.
 */
public interface BackedKpaElement<out B : Any> : KpaElement {
  /** The native backing element wrapped by this adapter. */
  public val backing: B
}

/**
 * Unwraps this [KpaElement] to its native backing value of type [B], or throws if this element is not a
 * [BackedKpaElement] whose backing is of type [B].
 *
 * Intended as the single-expression body of adapter-family `toXxxElement()` extension functions:
 * ```kotlin
 * fun KpaElement.toJsonElement(): JsonElement = requireBacking("kxs")
 * ```
 *
 * @param B The expected native backing type.
 * @param libraryName A short library name included in the error message (e.g. `"kxs"` or `"yamlkt"`).
 * @return The backing [B] value.
 * @throws IllegalStateException if this element has no native backing of type [B].
 */
public inline fun <reified B : Any> KpaElement.requireBacking(libraryName: String): B =
  (this as? BackedKpaElement<*>)?.backing as? B
    ?: error("cannot convert non-$libraryName KpaElement to ${B::class.simpleName}: ${this::class.simpleName}")
