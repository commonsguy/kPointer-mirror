package com.commonsware.kpointer.adapter

import com.commonsware.kpointer.KPointer
import de.infix.testBalloon.framework.core.testSuite
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.matchers.types.shouldBeSameInstanceAs
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf

private fun primitives(): ImmutableMap<String, KpaElement> =
  with(SimpleElementFactory) {
    persistentMapOf(
      "booleanTrue" to true.toPrimitive(),
      "string" to "hello".toPrimitive(),
      "null" to nullPrimitive,
      "int" to 1337.toPrimitive(),
    )
  }

val KpaStructExtensionsSuite by testSuite {
  test("root returns receiver") {
    val s: KpaStruct = SimpleStruct(primitives())
    s[KPointer.ROOT] shouldBeSameInstanceAs s
  }

  test("first level read") {
    val s: KpaStruct = SimpleStruct(primitives())
    (s[KPointer.from("/string")] as SimplePrimitive).value shouldBe "hello"
    (s[KPointer.from("/int")] as SimplePrimitive).value shouldBe 1337
    s[KPointer.from("/missing")] shouldBe null
  }

  test("primitive at intermediate throws") {
    val s: KpaStruct = SimpleStruct(primitives())
    shouldThrow<IllegalStateException> { s[KPointer.from("/string/0")] }
  }

  test("nested struct read") {
    val outer: KpaStruct = SimpleStruct(persistentMapOf("inner" to SimpleStruct(primitives())))
    (outer[KPointer.from("/inner/int")] as SimplePrimitive).value shouldBe 1337
  }

  test("nested list read") {
    val inner: KpaList = SimpleList(persistentListOf(SimplePrimitive("a"), SimplePrimitive("b")))
    val s: KpaStruct = SimpleStruct(persistentMapOf("arr" to inner))
    s[KPointer.from("/arr")].shouldBeInstanceOf<KpaList>()
    (s[KPointer.from("/arr/1")] as SimplePrimitive).value shouldBe "b"
  }

  test("applyToStruct: primitive in remainder path throws") {
    val s: KpaStruct = SimpleStruct(persistentMapOf("prim" to SimplePrimitive("value")))
    shouldThrow<IllegalStateException> {
      applyToStruct(s, KPointer.from("/prim/nested"), SimplePrimitive("new"), SimpleElementFactory)
    }
  }

  test("applyToStruct: absent key in remainder path throws") {
    val s: KpaStruct = SimpleStruct(persistentMapOf("nested" to SimpleStruct(persistentMapOf())))
    shouldThrow<IllegalStateException> {
      applyToStruct(s, KPointer.from("/nested/missing/key"), SimplePrimitive("new"), SimpleElementFactory)
    }
  }

  test("applyToStruct: direct assignment at root") {
    val s: KpaStruct = SimpleStruct(persistentMapOf("old" to SimplePrimitive("value")))
    val updated = applyToStruct(s, KPointer.from("/old"), SimplePrimitive("new"), SimpleElementFactory)
    (updated[KPointer.from("/old")] as SimplePrimitive).value shouldBe "new"
  }

  test("applyToStruct: nested struct update") {
    val inner = SimpleStruct(persistentMapOf("key" to SimplePrimitive("old")))
    val s: KpaStruct = SimpleStruct(persistentMapOf("nested" to inner))
    val updated = applyToStruct(s, KPointer.from("/nested/key"), SimplePrimitive("new"), SimpleElementFactory)
    (updated[KPointer.from("/nested/key")] as SimplePrimitive).value shouldBe "new"
  }

  test("applyToStruct: nested list update") {
    val list = SimpleList(persistentListOf(SimplePrimitive("a")))
    val s: KpaStruct = SimpleStruct(persistentMapOf("arr" to list))
    val updated = applyToStruct(s, KPointer.from("/arr/0"), SimplePrimitive("b"), SimpleElementFactory)
    (updated[KPointer.from("/arr/0")] as SimplePrimitive).value shouldBe "b"
  }

  test("removeFromStruct: key not found throws") {
    val s: KpaStruct = SimpleStruct(persistentMapOf("key" to SimplePrimitive("value")))
    shouldThrow<IllegalArgumentException> { removeFromStruct(s, KPointer.from("/missing"), SimpleElementFactory) }
  }

  test("removeFromStruct: primitive in remainder path throws") {
    val s: KpaStruct = SimpleStruct(persistentMapOf("prim" to SimplePrimitive("value")))
    shouldThrow<IllegalStateException> {
      removeFromStruct(s, KPointer.from("/prim/nested"), SimpleElementFactory)
    }
  }

  test("removeFromStruct: absent key in remainder path throws") {
    val s: KpaStruct = SimpleStruct(persistentMapOf("nested" to SimpleStruct(persistentMapOf())))
    shouldThrow<IllegalArgumentException> {
      removeFromStruct(s, KPointer.from("/nested/missing"), SimpleElementFactory)
    }
  }

  test("removeFromStruct: direct removal at root") {
    val s: KpaStruct = SimpleStruct(persistentMapOf("key1" to SimplePrimitive("v1"), "key2" to SimplePrimitive("v2")))
    val updated = removeFromStruct(s, KPointer.from("/key1"), SimpleElementFactory)
    updated[KPointer.from("/key1")] shouldBe null
    (updated[KPointer.from("/key2")] as SimplePrimitive).value shouldBe "v2"
  }

  test("removeFromStruct: nested struct removal") {
    val inner = SimpleStruct(persistentMapOf("keep" to SimplePrimitive("v1"), "remove" to SimplePrimitive("v2")))
    val s: KpaStruct = SimpleStruct(persistentMapOf("nested" to inner))
    val updated = removeFromStruct(s, KPointer.from("/nested/remove"), SimpleElementFactory)
    updated[KPointer.from("/nested/remove")] shouldBe null
    (updated[KPointer.from("/nested/keep")] as SimplePrimitive).value shouldBe "v1"
  }

  test("removeFromStruct: nested list removal") {
    val list = SimpleList(persistentListOf(SimplePrimitive("a"), SimplePrimitive("b")))
    val s: KpaStruct = SimpleStruct(persistentMapOf("arr" to list))
    val updated = removeFromStruct(s, KPointer.from("/arr/0"), SimpleElementFactory)
    val newList = updated[KPointer.from("/arr")].shouldBeInstanceOf<KpaList>()
    newList.size shouldBe 1
  }

  test("SimpleStruct.contains reports membership") {
    val struct = SimpleStruct(persistentMapOf("present" to SimplePrimitive("v")))

    struct.contains("present") shouldBe true
    struct.contains("absent") shouldBe false
  }
}
