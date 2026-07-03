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
import de.infix.testBalloon.framework.core.testSuite
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf

val CanonicalErrorKindTestSuite by testSuite {
  test("ResolveThroughPrimitive") {
    val error =
      shouldThrow<ResolveThroughPrimitive> {
        SimpleStruct(persistentMapOf("a" to SimplePrimitive("x")))[KPointer.from("/a/b")]
      }

    error.canonicalErrorKind() shouldBe "resolve-through-primitive"
  }

  test("ResolveListIndexNotInteger") {
    val error =
      shouldThrow<ResolveListIndexNotInteger> {
        SimpleList(persistentListOf(SimplePrimitive("a")))[KPointer.from("/foo")]
      }

    error.canonicalErrorKind() shouldBe "resolve-list-index-not-integer"
  }

  test("MutateRoot") {
    val error =
      shouldThrow<MutateRoot> { SimpleStruct(persistentMapOf("a" to SimplePrimitive("x"))).mutate { remove("") } }

    error.canonicalErrorKind() shouldBe "mutate-root"
  }

  test("MutateRemoveAbsent") {
    val error =
      shouldThrow<MutateRemoveAbsent> {
        SimpleStruct(persistentMapOf("a" to SimplePrimitive("x"))).mutate { remove("/missing") }
      }

    error.canonicalErrorKind() shouldBe "mutate-remove-absent"
  }

  test("MutateThroughNonContainer") {
    val error =
      shouldThrow<MutateThroughNonContainer> {
        SimpleStruct(persistentMapOf("a" to SimplePrimitive("x"))).mutate { "/a/b" to "y" }
      }

    error.canonicalErrorKind() shouldBe "mutate-through-non-container"
  }

  test("MutateListIndexNotInteger") {
    val error =
      shouldThrow<MutateListIndexNotInteger> {
        SimpleList(persistentListOf(SimplePrimitive("a"))).mutate { "/foo" to "x" }
      }

    error.canonicalErrorKind() shouldBe "mutate-invalid-list-index"
  }

  test("MutateListIndexOutOfRange") {
    val error =
      shouldThrow<MutateListIndexOutOfRange> {
        SimpleList(persistentListOf(SimplePrimitive("a"))).mutate { "/5" to "x" }
      }

    error.canonicalErrorKind() shouldBe "mutate-invalid-list-index"
  }

  test("MutateAppendTokenMisused") {
    val error =
      shouldThrow<MutateAppendTokenMisused> {
        SimpleList(persistentListOf(SimplePrimitive("a"))).mutate { remove("/-") }
      }

    error.canonicalErrorKind() shouldBe "mutate-append-token-misused"
  }
}
