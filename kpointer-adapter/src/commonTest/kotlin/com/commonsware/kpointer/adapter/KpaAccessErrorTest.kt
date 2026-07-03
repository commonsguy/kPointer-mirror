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
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf

val KpaAccessErrorTestSuite by testSuite {
  testSuite("resolve errors throw specific subtypes") {
    test("through primitive") {
      shouldThrow<ResolveThroughPrimitive> {
        SimpleStruct(persistentMapOf("a" to SimplePrimitive("x")))[KPointer.from("/a/b")]
      }
    }

    test("list index not integer") {
      shouldThrow<ResolveListIndexNotInteger> {
        SimpleList(persistentListOf(SimplePrimitive("a")))[KPointer.from("/foo")]
      }
    }
  }

  testSuite("mutate errors throw specific subtypes") {
    test("root mutation") {
      shouldThrow<MutateRoot> { SimpleStruct(persistentMapOf("a" to SimplePrimitive("x"))).mutate { remove("") } }
    }

    test("remove absent key") {
      shouldThrow<MutateRemoveAbsent> {
        SimpleStruct(persistentMapOf("a" to SimplePrimitive("x"))).mutate { remove("/missing") }
      }
    }

    test("through non-container") {
      shouldThrow<MutateThroughNonContainer> {
        SimpleStruct(persistentMapOf("a" to SimplePrimitive("x"))).mutate { "/a/b" to "y" }
      }
    }

    test("list index not integer") {
      shouldThrow<MutateListIndexNotInteger> {
        SimpleList(persistentListOf(SimplePrimitive("a"))).mutate { "/foo" to "x" }
      }
    }

    test("list index out of range") {
      shouldThrow<MutateListIndexOutOfRange> {
        SimpleList(persistentListOf(SimplePrimitive("a"))).mutate { "/5" to "x" }
      }
    }

    test("append token misused") {
      shouldThrow<MutateAppendTokenMisused> {
        SimpleList(persistentListOf(SimplePrimitive("a"))).mutate { remove("/-") }
      }
    }
  }

  testSuite("subtypes remain their standard-library types") {
    test("out of range remains IndexOutOfBoundsException") {
      shouldThrow<IndexOutOfBoundsException> {
        SimpleList(persistentListOf(SimplePrimitive("a"))).mutate { "/5" to "x" }
      }
    }

    test("root remains IllegalArgumentException") {
      shouldThrow<IllegalArgumentException> {
        SimpleStruct(persistentMapOf("a" to SimplePrimitive("x"))).mutate { remove("") }
      }
    }
  }
}
