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
 * Marker for every failure the adapter raises while resolving a pointer against, or mutating, a document.
 *
 * This is a `sealed interface` rather than a `sealed class` because its implementors extend different standard-library
 * exception types ([IllegalStateException], [IllegalArgumentException], [IndexOutOfBoundsException]) so that callers
 * catching those types continue to work unchanged. The interface groups them into one exhaustive family that the
 * `kpointer-conformance` module maps to language-neutral `errorKind` strings. The canonical strings live in that
 * module, not here.
 */
public sealed interface KpaAccessError

/**
 * Resolution navigated *through* a primitive intermediate value (a string, number, boolean, or null).
 *
 * @param message A human-readable description of the failure.
 */
public class ResolveThroughPrimitive(message: String) : IllegalStateException(message), KpaAccessError

/**
 * Resolution used a segment that is not a non-negative integer to address a list.
 *
 * @param message A human-readable description of the failure.
 */
public class ResolveListIndexNotInteger(message: String) : IllegalStateException(message), KpaAccessError

/**
 * A mutation targeted the root pointer, which cannot be set or removed.
 *
 * @param message A human-readable description of the failure.
 */
public class MutateRoot(message: String) : IllegalArgumentException(message), KpaAccessError

/**
 * A remove mutation targeted a struct key that is not present.
 *
 * @param message A human-readable description of the failure.
 */
public class MutateRemoveAbsent(message: String) : IllegalArgumentException(message), KpaAccessError

/**
 * A mutation navigated into an intermediate segment that is absent or a primitive, so it is not a container.
 *
 * @param message A human-readable description of the failure.
 */
public class MutateThroughNonContainer(message: String) : IllegalStateException(message), KpaAccessError

/**
 * A mutation used a segment that is not a non-negative integer to address a list.
 *
 * @param message A human-readable description of the failure.
 */
public class MutateListIndexNotInteger(message: String) : IllegalStateException(message), KpaAccessError

/**
 * A mutation used a non-negative integer list index that is out of range for the target list.
 *
 * @param message A human-readable description of the failure.
 */
public class MutateListIndexOutOfRange(message: String) : IndexOutOfBoundsException(message), KpaAccessError

/**
 * A mutation used the append token `-` where it is not permitted (an intermediate position, or a removal).
 *
 * @param message A human-readable description of the failure.
 */
public class MutateAppendTokenMisused(message: String) : IllegalArgumentException(message), KpaAccessError
