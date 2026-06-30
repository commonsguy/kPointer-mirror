package com.commonsware.kpointer.adapter

import com.commonsware.kpointer.KPointer
import de.infix.testBalloon.framework.core.testSuite
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.matchers.types.shouldBeSameInstanceAs
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf

val KpaListExtensionsSuite by testSuite {
  test("root returns receiver") {
    val list: KpaList = SimpleList(persistentListOf(SimplePrimitive("a"), SimplePrimitive("b")))
    list[KPointer.ROOT] shouldBeSameInstanceAs list
  }

  test("first level index read") {
    val list: KpaList = SimpleList(persistentListOf(SimplePrimitive("a"), SimplePrimitive("b"), SimplePrimitive("c")))
    (list[KPointer.from("/0")] as SimplePrimitive).value shouldBe "a"
    (list[KPointer.from("/1")] as SimplePrimitive).value shouldBe "b"
    (list[KPointer.from("/2")] as SimplePrimitive).value shouldBe "c"
  }

  test("non-integer index throws") {
    val list: KpaList = SimpleList(persistentListOf(SimplePrimitive("a")))
    shouldThrow<IllegalStateException> { list[KPointer.from("/notAnInteger")] }
  }

  test("negative index throws") {
    val list: KpaList = SimpleList(persistentListOf(SimplePrimitive("a")))
    shouldThrow<IllegalStateException> { list[KPointer.from("/-1")] }
  }

  test("out of range index throws") {
    val list: KpaList = SimpleList(persistentListOf(SimplePrimitive("a")))
    shouldThrow<IndexOutOfBoundsException> { list[KPointer.from("/1337")] }
  }

  test("nested struct inside list") {
    val innerStruct: KpaStruct = SimpleStruct(persistentMapOf("key" to SimplePrimitive("value")))
    val list: KpaList = SimpleList(persistentListOf(SimplePrimitive("a"), innerStruct))
    list[KPointer.from("/1")].shouldBeInstanceOf<KpaStruct>()
    (list[KPointer.from("/1/key")] as SimplePrimitive).value shouldBe "value"
  }

  test("nested list inside list") {
    val innerList: KpaList = SimpleList(persistentListOf(SimplePrimitive("x"), SimplePrimitive("y")))
    val list: KpaList = SimpleList(persistentListOf(SimplePrimitive("a"), innerList))
    list[KPointer.from("/1")].shouldBeInstanceOf<KpaList>()
    (list[KPointer.from("/1/0")] as SimplePrimitive).value shouldBe "x"
  }

  test("primitive at intermediate throws") {
    val list: KpaList = SimpleList(persistentListOf(SimplePrimitive("a"), SimplePrimitive("b")))
    shouldThrow<IllegalStateException> { list[KPointer.from("/0/foo")] }
  }

  test("applyToList: append with dash") {
    val list: KpaList = SimpleList(persistentListOf(SimplePrimitive("a"), SimplePrimitive("b")))
    val updated = applyToList(list, KPointer.from("/-"), SimplePrimitive("c"), SimpleElementFactory)
    updated.size shouldBe 3
    (updated[KPointer.from("/2")] as SimplePrimitive).value shouldBe "c"
  }

  test("applyToList: direct index assignment") {
    val list: KpaList = SimpleList(persistentListOf(SimplePrimitive("a"), SimplePrimitive("b")))
    val updated = applyToList(list, KPointer.from("/1"), SimplePrimitive("x"), SimpleElementFactory)
    (updated[KPointer.from("/1")] as SimplePrimitive).value shouldBe "x"
  }

  test("applyToList: invalid index at root throws") {
    val list: KpaList = SimpleList(persistentListOf(SimplePrimitive("a")))
    shouldThrow<IllegalStateException> {
      applyToList(list, KPointer.from("/notAnInt"), SimplePrimitive("new"), SimpleElementFactory)
    }
  }

  test("applyToList: negative index at root throws") {
    val list: KpaList = SimpleList(persistentListOf(SimplePrimitive("a")))
    shouldThrow<IllegalStateException> {
      applyToList(list, KPointer.from("/-5"), SimplePrimitive("new"), SimpleElementFactory)
    }
  }

  test("applyToList: dash at intermediate throws") {
    val innerList = SimpleList(persistentListOf(SimplePrimitive("x")))
    val list: KpaList = SimpleList(persistentListOf(innerList))
    shouldThrow<IllegalArgumentException> {
      applyToList(list, KPointer.from("/-/0"), SimplePrimitive("new"), SimpleElementFactory)
    }
  }

  test("applyToList: invalid index at intermediate throws") {
    val innerList = SimpleList(persistentListOf(SimplePrimitive("x")))
    val list: KpaList = SimpleList(persistentListOf(innerList))
    shouldThrow<IllegalStateException> {
      applyToList(list, KPointer.from("/notAnInt/0"), SimplePrimitive("new"), SimpleElementFactory)
    }
  }

  test("applyToList: negative index at intermediate throws") {
    val innerList = SimpleList(persistentListOf(SimplePrimitive("x")))
    val list: KpaList = SimpleList(persistentListOf(innerList))
    shouldThrow<IllegalStateException> {
      applyToList(list, KPointer.from("/-1/0"), SimplePrimitive("new"), SimpleElementFactory)
    }
  }

  test("applyToList: primitive at intermediate throws") {
    val list: KpaList = SimpleList(persistentListOf(SimplePrimitive("a")))
    shouldThrow<IllegalStateException> {
      applyToList(list, KPointer.from("/0/nested"), SimplePrimitive("new"), SimpleElementFactory)
    }
  }

  test("applyToList: nested struct update") {
    val struct = SimpleStruct(persistentMapOf("key" to SimplePrimitive("old")))
    val list: KpaList = SimpleList(persistentListOf(struct))
    val updated = applyToList(list, KPointer.from("/0/key"), SimplePrimitive("new"), SimpleElementFactory)
    (updated[KPointer.from("/0/key")] as SimplePrimitive).value shouldBe "new"
  }

  test("applyToList: nested list update") {
    val innerList = SimpleList(persistentListOf(SimplePrimitive("a")))
    val list: KpaList = SimpleList(persistentListOf(innerList))
    val updated = applyToList(list, KPointer.from("/0/0"), SimplePrimitive("b"), SimpleElementFactory)
    (updated[KPointer.from("/0/0")] as SimplePrimitive).value shouldBe "b"
  }

  test("removeFromList: dash at root throws") {
    val list: KpaList = SimpleList(persistentListOf(SimplePrimitive("a")))
    shouldThrow<IllegalArgumentException> { removeFromList(list, KPointer.from("/-"), SimpleElementFactory) }
  }

  test("removeFromList: direct removal at root") {
    val list: KpaList = SimpleList(persistentListOf(SimplePrimitive("a"), SimplePrimitive("b"), SimplePrimitive("c")))
    val updated = removeFromList(list, KPointer.from("/1"), SimpleElementFactory)
    updated.size shouldBe 2
    (updated[KPointer.from("/0")] as SimplePrimitive).value shouldBe "a"
    (updated[KPointer.from("/1")] as SimplePrimitive).value shouldBe "c"
  }

  test("removeFromList: invalid index at root throws") {
    val list: KpaList = SimpleList(persistentListOf(SimplePrimitive("a")))
    shouldThrow<IllegalStateException> { removeFromList(list, KPointer.from("/notAnInt"), SimpleElementFactory) }
  }

  test("removeFromList: negative index at root throws") {
    val list: KpaList = SimpleList(persistentListOf(SimplePrimitive("a")))
    shouldThrow<IllegalStateException> { removeFromList(list, KPointer.from("/-1"), SimpleElementFactory) }
  }

  test("removeFromList: dash at intermediate throws") {
    val innerList = SimpleList(persistentListOf(SimplePrimitive("x")))
    val list: KpaList = SimpleList(persistentListOf(innerList))
    shouldThrow<IllegalArgumentException> { removeFromList(list, KPointer.from("/-/0"), SimpleElementFactory) }
  }

  test("removeFromList: invalid index at intermediate throws") {
    val innerList = SimpleList(persistentListOf(SimplePrimitive("x")))
    val list: KpaList = SimpleList(persistentListOf(innerList))
    shouldThrow<IllegalStateException> { removeFromList(list, KPointer.from("/notAnInt/0"), SimpleElementFactory) }
  }

  test("removeFromList: negative index at intermediate throws") {
    val innerList = SimpleList(persistentListOf(SimplePrimitive("x")))
    val list: KpaList = SimpleList(persistentListOf(innerList))
    shouldThrow<IllegalStateException> { removeFromList(list, KPointer.from("/-1/0"), SimpleElementFactory) }
  }

  test("removeFromList: primitive at intermediate throws") {
    val list: KpaList = SimpleList(persistentListOf(SimplePrimitive("a")))
    shouldThrow<IllegalStateException> { removeFromList(list, KPointer.from("/0/nested"), SimpleElementFactory) }
  }

  test("removeFromList: nested struct removal") {
    val struct = SimpleStruct(persistentMapOf("keep" to SimplePrimitive("v1"), "remove" to SimplePrimitive("v2")))
    val list: KpaList = SimpleList(persistentListOf(struct))
    val updated = removeFromList(list, KPointer.from("/0/remove"), SimpleElementFactory)
    (updated[KPointer.from("/0/keep")] as SimplePrimitive).value shouldBe "v1"
  }

  test("removeFromList: nested list removal") {
    val innerList = SimpleList(persistentListOf(SimplePrimitive("a"), SimplePrimitive("b")))
    val list: KpaList = SimpleList(persistentListOf(innerList))
    val updated = removeFromList(list, KPointer.from("/0/0"), SimpleElementFactory)
    val newInnerList = updated[KPointer.from("/0")].shouldBeInstanceOf<KpaList>()
    newInnerList.size shouldBe 1
  }
}
