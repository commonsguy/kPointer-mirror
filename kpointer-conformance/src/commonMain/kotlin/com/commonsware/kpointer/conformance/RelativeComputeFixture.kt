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

@file:Suppress("detekt:LibraryEntitiesShouldNotBePublic")

package com.commonsware.kpointer.conformance

import dev.drewhamilton.poko.Poko
import kotlinx.serialization.Serializable

/**
 * A single conformance fixture for the relative-pointer compute operation (`KPointer.minus(KPointer)`).
 *
 * The runner parses [from] and [to] as RFC 6901 pointers, computes `from - to`, and compares the result with
 * [expectedRelative].
 *
 * The computed relative pointer satisfies the invariant `(KPointer.fromKPointer(from) + expectedRelative) ==
 * RelativePointerResult.Pointer(KPointer.fromKPointer(to))`.
 *
 * @param name Unique fixture identifier.
 * @param description Optional human-readable description.
 * @param from The RFC 6901 string of the starting pointer.
 * @param to The RFC 6901 string of the target pointer.
 * @param expectedRelative The expected relative JSON pointer string produced by `from - to`.
 */
@Poko
@Serializable
public class RelativeComputeFixture(
  public val name: String,
  public val description: String? = null,
  public val from: String,
  public val to: String,
  public val expectedRelative: String,
)
