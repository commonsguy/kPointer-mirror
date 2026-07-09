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
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf

val AdapterUnitTestResidualSuite by testSuite {

  // ─── KpaList.get() negative index (line 42 takeIf false branch) ─────────────

  test("KpaList.get: negative index throws ResolveListIndexNotInteger") {
    val list = SimpleList(persistentListOf(SimplePrimitive("a")))

    shouldThrow<IllegalStateException> { list[KPointer.from("/-1")] }
  }

  // ─── listIndex() negative index (line 91 takeIf false branch) ───────────────

  test("applyToList: negative index throws MutateListIndexNotInteger") {
    val list = SimpleList(persistentListOf(SimplePrimitive("a")))

    shouldThrow<IllegalStateException> {
      applyToList(list, KPointer.from("/-1"), SimplePrimitive("new"), SimpleElementFactory)
    }
  }

  // ─── KpaList.get() depth > 1 (lines 49-52 of KpaListExtensions.kt) ──────────

  test("KpaList.get depth>1: nested struct resolves through list") {
    val inner = SimpleStruct(persistentMapOf("key" to SimplePrimitive("val")))
    val list = SimpleList(persistentListOf(inner))

    list.stringAt("/0/key") shouldBe "val"
  }

  test("KpaList.get depth>1: nested list resolves through list") {
    val inner = SimpleList(persistentListOf(SimplePrimitive("x")))
    val list = SimpleList(persistentListOf(inner))

    list.stringAt("/0/0") shouldBe "x"
  }

  test("KpaList.get depth>1: primitive at intermediate throws") {
    val list = SimpleList(persistentListOf(SimplePrimitive("a")))

    shouldThrow<IllegalStateException> { list[KPointer.from("/0/nested")] }
  }

  // ─── applyToList intermediate path (lines 75-82 of KpaListExtensions.kt) ────

  test("applyToList: dash at intermediate throws MutateAppendTokenMisused") {
    val inner = SimpleList(persistentListOf(SimplePrimitive("x")))
    val list = SimpleList(persistentListOf(inner))

    shouldThrow<IllegalArgumentException> {
      applyToList(list, KPointer.from("/-/0"), SimplePrimitive("new"), SimpleElementFactory)
    }
  }

  test("applyToList: nested struct at intermediate applies update") {
    val struct = SimpleStruct(persistentMapOf("key" to SimplePrimitive("old")))
    val list = SimpleList(persistentListOf(struct))

    val updated = applyToList(list, KPointer.from("/0/key"), SimplePrimitive("new"), SimpleElementFactory)

    updated.stringAt("/0/key") shouldBe "new"
  }

  test("applyToList: nested list at intermediate applies update") {
    val inner = SimpleList(persistentListOf(SimplePrimitive("a")))
    val list = SimpleList(persistentListOf(inner))

    val updated = applyToList(list, KPointer.from("/0/0"), SimplePrimitive("b"), SimpleElementFactory)

    updated.stringAt("/0/0") shouldBe "b"
  }

  test("applyToList: primitive at intermediate throws MutateThroughNonContainer") {
    val list = SimpleList(persistentListOf(SimplePrimitive("a")))

    shouldThrow<IllegalStateException> {
      applyToList(list, KPointer.from("/0/nested"), SimplePrimitive("new"), SimpleElementFactory)
    }
  }

  // ─── removeFromList intermediate path (lines 107, 115-119 of KpaListExtensions.kt) ──

  test("removeFromList: dash at intermediate throws with intermediate message") {
    val inner = SimpleList(persistentListOf(SimplePrimitive("x")))
    val list = SimpleList(persistentListOf(inner))

    shouldThrow<IllegalArgumentException> { removeFromList(list, KPointer.from("/-/0"), SimpleElementFactory) }
  }

  test("removeFromList: nested struct removal via intermediate") {
    val struct = SimpleStruct(persistentMapOf("keep" to SimplePrimitive("v1"), "drop" to SimplePrimitive("v2")))
    val list = SimpleList(persistentListOf(struct))

    val updated = removeFromList(list, KPointer.from("/0/drop"), SimpleElementFactory)

    updated.stringAt("/0/keep") shouldBe "v1"
  }

  test("removeFromList: nested list removal via intermediate") {
    val inner = SimpleList(persistentListOf(SimplePrimitive("a"), SimplePrimitive("b")))
    val list = SimpleList(persistentListOf(inner))

    val updated = removeFromList(list, KPointer.from("/0/0"), SimpleElementFactory)

    updated[KPointer.from("/0")].shouldBeInstanceOf<KpaList>().size shouldBe 1
  }

  test("removeFromList: primitive at intermediate throws MutateThroughNonContainer") {
    val list = SimpleList(persistentListOf(SimplePrimitive("a")))

    shouldThrow<IllegalStateException> { removeFromList(list, KPointer.from("/0/nested"), SimpleElementFactory) }
  }

  // ─── KpaStructExtensions.kt: applyToStruct absent-key branch (line 66) ──────

  test("applyToStruct: absent key at intermediate throws with absent-key message") {
    val s = SimpleStruct(persistentMapOf<String, KpaElement>())

    shouldThrow<IllegalStateException> {
      applyToStruct(s, KPointer.from("/absent/key"), SimplePrimitive("new"), SimpleElementFactory)
    }
  }

  // ─── KpaStructExtensions.kt: removeFromStruct (lines 84, 88) ─────────────────

  test("removeFromStruct: nested struct at intermediate removes target key") {
    val inner = SimpleStruct(persistentMapOf("keep" to SimplePrimitive("v1"), "drop" to SimplePrimitive("v2")))
    val outer = SimpleStruct(persistentMapOf("nested" to inner))

    val updated = removeFromStruct(outer, KPointer.from("/nested/drop"), SimpleElementFactory)

    updated[KPointer.from("/nested/drop")] shouldBe null
    updated.stringAt("/nested/keep") shouldBe "v1"
  }

  test("removeFromStruct: primitive at intermediate throws MutateThroughNonContainer") {
    val s = SimpleStruct(persistentMapOf("prim" to SimplePrimitive("value")))

    shouldThrow<IllegalStateException> { removeFromStruct(s, KPointer.from("/prim/nested"), SimpleElementFactory) }
  }

  test("removeFromStruct: absent key at intermediate throws with absent-key message") {
    val s = SimpleStruct(persistentMapOf<String, KpaElement>())

    shouldThrow<IllegalStateException> { removeFromStruct(s, KPointer.from("/absent/key"), SimpleElementFactory) }
  }

  // ─── SimpleKpaImpls.kt lines 112, 148 ────────────────────────────────────────

  test("SimpleElementFactory: Float.toPrimitive wraps value") {
    val prim = with(SimpleElementFactory) { 1.5f.toPrimitive() }

    (prim as SimplePrimitive).value shouldBe 1.5f
  }

  test("SimpleStruct.contains returns true for present key and false for absent") {
    val struct = SimpleStruct(persistentMapOf("present" to SimplePrimitive("v")))

    struct.contains("present") shouldBe true
    struct.contains("absent") shouldBe false
  }

  // ─── KpaStructMutationScope: uncovered String.to() and KPointer.to() overloads ──
  // Each String.to(X) delegates to KPointer.to(X), covering both lines per test.
  // Lines 75,82,89,96,103,110,117,132,139,146,153,160,167 of KpaStructMutationScope.kt

  test("KpaStructMutationScope: String.to(Boolean) sets boolean leaf") {
    val result = SimpleStruct(persistentMapOf("flag" to SimplePrimitive(false))).mutate { "/flag" to true }

    ((result as SimpleStruct)["flag"] as SimplePrimitive).value shouldBe true
  }

  test("KpaStructMutationScope: String.to(Int) sets int leaf") {
    val result = SimpleStruct(persistentMapOf("n" to SimplePrimitive(0))).mutate { "/n" to 42 }

    ((result as SimpleStruct)["n"] as SimplePrimitive).value shouldBe 42
  }

  test("KpaStructMutationScope: String.to(Long) sets long leaf") {
    val result = SimpleStruct(persistentMapOf("n" to SimplePrimitive(0L))).mutate { "/n" to 99L }

    ((result as SimpleStruct)["n"] as SimplePrimitive).value shouldBe 99L
  }

  test("KpaStructMutationScope: String.to(Float) sets float leaf") {
    val result = SimpleStruct(persistentMapOf("n" to SimplePrimitive(0f))).mutate { "/n" to 1.5f }

    ((result as SimpleStruct)["n"] as SimplePrimitive).value shouldBe 1.5f
  }

  test("KpaStructMutationScope: String.to(Double) sets double leaf") {
    val result = SimpleStruct(persistentMapOf("n" to SimplePrimitive(0.0))).mutate { "/n" to 3.14 }

    ((result as SimpleStruct)["n"] as SimplePrimitive).value shouldBe 3.14
  }

  test("KpaStructMutationScope: String.to(Nothing?) sets null leaf") {
    val result = SimpleStruct(persistentMapOf("x" to SimplePrimitive("old"))).mutate { "/x" to null }

    ((result as SimpleStruct)["x"] as SimplePrimitive).value shouldBe null
  }

  test("KpaStructMutationScope: String.to(KpaElement) sets element leaf") {
    val elem: KpaElement = SimplePrimitive("hello")
    val result = SimpleStruct(persistentMapOf("x" to SimplePrimitive("old"))).mutate { "/x" to elem }

    ((result as SimpleStruct)["x"] as SimplePrimitive).value shouldBe "hello"
  }

  // ─── KpaListMutationScope: uncovered overloads and build/mutate paths ─────────
  // Lines 60,75,82,89,96,103,110,117,132,139,146,153,160,167,174,187 of KpaListMutationScope.kt

  test("KpaListMutationScope: String.to(Boolean) sets boolean element") {
    val list = SimpleList(persistentListOf(SimplePrimitive(false)))

    val result = list.mutate { "/0" to true } as SimpleList

    (result[0] as SimplePrimitive).value shouldBe true
  }

  test("KpaListMutationScope: String.to(Int) sets int element") {
    val list = SimpleList(persistentListOf(SimplePrimitive(0)))

    val result = list.mutate { "/0" to 42 } as SimpleList

    (result[0] as SimplePrimitive).value shouldBe 42
  }

  test("KpaListMutationScope: String.to(Long) sets long element") {
    val list = SimpleList(persistentListOf(SimplePrimitive(0L)))

    val result = list.mutate { "/0" to 99L } as SimpleList

    (result[0] as SimplePrimitive).value shouldBe 99L
  }

  test("KpaListMutationScope: String.to(Float) sets float element") {
    val list = SimpleList(persistentListOf(SimplePrimitive(0f)))

    val result = list.mutate { "/0" to 1.5f } as SimpleList

    (result[0] as SimplePrimitive).value shouldBe 1.5f
  }

  test("KpaListMutationScope: String.to(Double) sets double element") {
    val list = SimpleList(persistentListOf(SimplePrimitive(0.0)))

    val result = list.mutate { "/0" to 3.14 } as SimpleList

    (result[0] as SimplePrimitive).value shouldBe 3.14
  }

  test("KpaListMutationScope: String.to(Nothing?) sets null element") {
    val list = SimpleList(persistentListOf(SimplePrimitive("a")))

    val result = list.mutate { "/0" to null } as SimpleList

    (result[0] as SimplePrimitive).value shouldBe null
  }

  test("KpaListMutationScope: String.to(KpaElement) sets element via KpaElement overload") {
    val elem: KpaElement = SimplePrimitive("hello")
    val list = SimpleList(persistentListOf(SimplePrimitive("old")))

    val result = list.mutate { "/0" to elem } as SimpleList

    (result[0] as SimplePrimitive).value shouldBe "hello"
  }

  test("KpaListMutationScope: KPointer.to(KpaElement) sets element") {
    val pointer = KPointer.from("/0")
    val elem: KpaElement = SimplePrimitive("new")
    val list = SimpleList(persistentListOf(SimplePrimitive("old")))

    val result = list.mutate { pointer to elem } as SimpleList

    (result[0] as SimplePrimitive).value shouldBe "new"
  }

  test("KpaListMutationScope: root pointer in to throws MutateRoot") {
    val list = SimpleList(persistentListOf(SimplePrimitive("a")))

    shouldThrow<IllegalArgumentException> { list.mutate { "" to "value" } }
  }

  test("KpaListMutationScope: root pointer in remove throws MutateRoot") {
    val list = SimpleList(persistentListOf(SimplePrimitive("a")))

    shouldThrow<IllegalArgumentException> { list.mutate { remove("") } }
  }

  // ─── Array-index grammar (RFC 6902): leading zeros, non-ASCII digits, and sign characters are rejected ───

  test("KpaList.get: leading-zero index throws ResolveListIndexNotInteger") {
    val list = SimpleList(persistentListOf(SimplePrimitive("a"), SimplePrimitive("b")))

    shouldThrow<ResolveListIndexNotInteger> { list[KPointer.from("/01")] }
  }

  test("KpaList.get: non-ASCII digit index throws ResolveListIndexNotInteger") {
    val list = SimpleList(persistentListOf(SimplePrimitive("a")))

    shouldThrow<ResolveListIndexNotInteger> { list[KPointer.from("/٤")] }
  }

  test("KpaList.get: '+'-prefixed index throws ResolveListIndexNotInteger") {
    val list = SimpleList(persistentListOf(SimplePrimitive("a")))

    shouldThrow<ResolveListIndexNotInteger> { list[KPointer.from("/+1")] }
  }

  test("applyToList: leading-zero index throws MutateListIndexNotInteger") {
    val list = SimpleList(persistentListOf(SimplePrimitive("a"), SimplePrimitive("b")))

    shouldThrow<MutateListIndexNotInteger> {
      applyToList(list, KPointer.from("/01"), SimplePrimitive("new"), SimpleElementFactory)
    }
  }

  test("KpaList.get: empty segment throws ResolveListIndexNotInteger") {
    val list = SimpleList(persistentListOf(SimplePrimitive("a")))

    shouldThrow<ResolveListIndexNotInteger> { list[KPointer.from("/")] }
  }

  // ─── KpaStructExtensions.kt: get() absent-intermediate key resolves to absent, not an error ───

  test("KpaStruct.get: absent intermediate key resolves to null (absent)") {
    val struct = SimpleStruct(persistentMapOf("a" to SimplePrimitive("x")))

    struct[KPointer.from("/missing/deeper")] shouldBe null
  }
}
