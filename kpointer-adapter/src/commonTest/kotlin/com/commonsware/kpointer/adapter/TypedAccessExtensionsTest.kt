package com.commonsware.kpointer.adapter

import com.commonsware.kpointer.KPointer
import de.infix.testBalloon.framework.core.testSuite
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf

private fun primitivesMap(): ImmutableMap<String, KpaElement> =
  with(SimpleElementFactory) {
    persistentMapOf(
      "string" to "hello".toPrimitive(),
      "boolean" to true.toPrimitive(),
      "int" to 42.toPrimitive(),
      "long" to 1337L.toPrimitive(),
      "double" to 3.14.toPrimitive(),
      "null" to nullPrimitive,
    )
  }

val TypedAccessExtensionsSuite by testSuite {
  testSuite("KpaStruct typed access with KPointer") {
    val s: KpaStruct = SimpleStruct(primitivesMap())

    test("stringAt returns string value") { s.stringAt(KPointer.from("/string")) shouldBe "hello" }

    test("stringAt returns null for absent path") { s.stringAt(KPointer.from("/missing")) shouldBe null }

    test("stringAt returns null for non-string type") { s.stringAt(KPointer.from("/int")) shouldBe null }

    test("booleanAt returns boolean value") { s.booleanAt(KPointer.from("/boolean")) shouldBe true }

    test("booleanAt returns null for absent path") { s.booleanAt(KPointer.from("/missing")) shouldBe null }

    test("booleanAt returns null for non-boolean type") { s.booleanAt(KPointer.from("/string")) shouldBe null }

    test("longAt returns integer value") { s.longAt(KPointer.from("/int")) shouldBe 42L }

    test("longAt returns long value") { s.longAt(KPointer.from("/long")) shouldBe 1337L }

    test("longAt returns null for absent path") { s.longAt(KPointer.from("/missing")) shouldBe null }

    test("longAt returns null for non-numeric type") { s.longAt(KPointer.from("/string")) shouldBe null }

    test("longAt returns null for double with fractional part") { s.longAt(KPointer.from("/double")) shouldBe null }

    test("doubleAt returns integer value") { s.doubleAt(KPointer.from("/int")) shouldBe 42.0 }

    test("doubleAt returns long value") { s.doubleAt(KPointer.from("/long")) shouldBe 1337.0 }

    test("doubleAt returns double value") { s.doubleAt(KPointer.from("/double")) shouldBe 3.14 }

    test("doubleAt returns null for absent path") { s.doubleAt(KPointer.from("/missing")) shouldBe null }

    test("doubleAt returns null for non-numeric type") { s.doubleAt(KPointer.from("/string")) shouldBe null }

    test("primitiveAt returns KpaPrimitive for string") {
      s.primitiveAt(KPointer.from("/string"))?.stringOrNull shouldBe "hello"
    }

    test("primitiveAt returns null for absent path") { s.primitiveAt(KPointer.from("/missing")) shouldBe null }

    test("structAt returns nested struct") {
      val outer = SimpleStruct(persistentMapOf("inner" to SimpleStruct(primitivesMap())))
      outer.structAt(KPointer.from("/inner"))?.stringAt(KPointer.from("/string")) shouldBe "hello"
    }

    test("structAt returns null for absent path") { s.structAt(KPointer.from("/missing")) shouldBe null }

    test("structAt returns null for non-struct type") { s.structAt(KPointer.from("/string")) shouldBe null }

    test("listAt returns nested list") {
      val list = SimpleList(persistentListOf(SimplePrimitive("a"), SimplePrimitive("b")))
      val outer = SimpleStruct(persistentMapOf("list" to list))
      outer.listAt(KPointer.from("/list"))?.stringAt(KPointer.from("/0")) shouldBe "a"
    }

    test("listAt returns null for absent path") { s.listAt(KPointer.from("/missing")) shouldBe null }

    test("listAt returns null for non-list type") { s.listAt(KPointer.from("/string")) shouldBe null }

    test("null primitive returns null for stringAt") { s.stringAt(KPointer.from("/null")) shouldBe null }

    test("null primitive returns null for booleanAt") { s.booleanAt(KPointer.from("/null")) shouldBe null }

    test("null primitive returns null for longAt") { s.longAt(KPointer.from("/null")) shouldBe null }

    test("null primitive returns null for doubleAt") { s.doubleAt(KPointer.from("/null")) shouldBe null }

    test("null primitive returns KpaPrimitive for primitiveAt") {
      s.primitiveAt(KPointer.from("/null")) shouldBe s[KPointer.from("/null")]
    }

    test("stringAt returns null for nested struct") {
      val outer =
        SimpleStruct(persistentMapOf("inner" to SimpleStruct(persistentMapOf("key" to SimplePrimitive("value")))))
      outer.stringAt(KPointer.from("/inner")) shouldBe null
    }

    test("primitiveAt returns null for nested struct") {
      val outer =
        SimpleStruct(persistentMapOf("inner" to SimpleStruct(persistentMapOf("key" to SimplePrimitive("value")))))
      outer.primitiveAt(KPointer.from("/inner")) shouldBe null
    }
  }

  testSuite("KpaStruct typed access with String path") {
    val s: KpaStruct = SimpleStruct(primitivesMap())

    test("stringAt with string path") { s.stringAt("/string") shouldBe "hello" }

    test("booleanAt with string path") { s.booleanAt("/boolean") shouldBe true }

    test("longAt with string path") { s.longAt("/int") shouldBe 42L }

    test("doubleAt with string path") { s.doubleAt("/double") shouldBe 3.14 }

    test("primitiveAt with string path") { s.primitiveAt("/string")?.stringOrNull shouldBe "hello" }

    test("structAt with string path") {
      val outer = SimpleStruct(persistentMapOf("inner" to SimpleStruct(primitivesMap())))
      outer.structAt("/inner")?.stringAt("/string") shouldBe "hello"
    }

    test("listAt with string path") {
      val list = SimpleList(persistentListOf(SimplePrimitive("a"), SimplePrimitive("b")))
      val outer = SimpleStruct(persistentMapOf("list" to list))
      outer.listAt("/list")?.stringAt("/0") shouldBe "a"
    }

    test("invalid path throws IllegalArgumentException") {
      shouldThrow<IllegalArgumentException> { s.stringAt("..invalid") }
    }
  }

  testSuite("KpaList typed access with KPointer") {
    val list =
      SimpleList(
        persistentListOf(
          SimplePrimitive("a"),
          SimplePrimitive(true),
          SimplePrimitive(42),
          SimplePrimitive(3.14),
          SimplePrimitive(null),
        )
      )

    test("stringAt returns string value from list") { list.stringAt(KPointer.from("/0")) shouldBe "a" }

    test("stringAt throws for out-of-range index") {
      shouldThrow<IndexOutOfBoundsException> { list.stringAt(KPointer.from("/99")) }
    }

    test("booleanAt returns boolean value from list") { list.booleanAt(KPointer.from("/1")) shouldBe true }

    test("longAt returns numeric value from list") { list.longAt(KPointer.from("/2")) shouldBe 42L }

    test("doubleAt returns numeric value from list") { list.doubleAt(KPointer.from("/3")) shouldBe 3.14 }

    test("primitiveAt returns KpaPrimitive from list") {
      list.primitiveAt(KPointer.from("/0"))?.stringOrNull shouldBe "a"
    }

    test("structAt returns nested struct from list") {
      val innerStruct = SimpleStruct(persistentMapOf("key" to SimplePrimitive("value")))
      val listWithStruct = SimpleList(persistentListOf(innerStruct))
      listWithStruct.structAt(KPointer.from("/0"))?.stringAt(KPointer.from("/key")) shouldBe "value"
    }

    test("structAt returns null for non-struct in list") { list.structAt(KPointer.from("/0")) shouldBe null }

    test("listAt returns nested list from list") {
      val innerList = SimpleList(persistentListOf(SimplePrimitive("x")))
      val listWithList = SimpleList(persistentListOf(innerList))
      listWithList.listAt(KPointer.from("/0"))?.stringAt(KPointer.from("/0")) shouldBe "x"
    }

    test("listAt returns null for non-list in list") { list.listAt(KPointer.from("/0")) shouldBe null }

    test("stringAt returns null for struct in list") {
      val innerStruct = SimpleStruct(persistentMapOf("key" to SimplePrimitive("value")))
      val listWithStruct = SimpleList(persistentListOf(innerStruct))
      listWithStruct.stringAt(KPointer.from("/0")) shouldBe null
    }

    test("primitiveAt returns null for struct in list") {
      val innerStruct = SimpleStruct(persistentMapOf("key" to SimplePrimitive("value")))
      val listWithStruct = SimpleList(persistentListOf(innerStruct))
      listWithStruct.primitiveAt(KPointer.from("/0")) shouldBe null
    }

    test("null primitive in list returns null for typed access") {
      list.stringAt(KPointer.from("/4")) shouldBe null
      list.booleanAt(KPointer.from("/4")) shouldBe null
      list.longAt(KPointer.from("/4")) shouldBe null
      list.doubleAt(KPointer.from("/4")) shouldBe null
    }

    test("booleanAt returns null for struct in list") {
      val innerStruct = SimpleStruct(persistentMapOf("key" to SimplePrimitive("value")))
      val listWithStruct = SimpleList(persistentListOf(innerStruct))
      listWithStruct.booleanAt(KPointer.from("/0")) shouldBe null
    }

    test("longAt returns null for struct in list") {
      val innerStruct = SimpleStruct(persistentMapOf("key" to SimplePrimitive("value")))
      val listWithStruct = SimpleList(persistentListOf(innerStruct))
      listWithStruct.longAt(KPointer.from("/0")) shouldBe null
    }

    test("doubleAt returns null for struct in list") {
      val innerStruct = SimpleStruct(persistentMapOf("key" to SimplePrimitive("value")))
      val listWithStruct = SimpleList(persistentListOf(innerStruct))
      listWithStruct.doubleAt(KPointer.from("/0")) shouldBe null
    }
  }

  testSuite("KpaList typed access with String path") {
    val list =
      SimpleList(
        persistentListOf(SimplePrimitive("a"), SimplePrimitive(true), SimplePrimitive(42), SimplePrimitive(3.14))
      )

    test("stringAt with string path") { list.stringAt("/0") shouldBe "a" }

    test("booleanAt with string path") { list.booleanAt("/1") shouldBe true }

    test("longAt with string path") { list.longAt("/2") shouldBe 42L }

    test("doubleAt with string path") { list.doubleAt("/3") shouldBe 3.14 }

    test("primitiveAt with string path") { list.primitiveAt("/0")?.stringOrNull shouldBe "a" }

    test("structAt with string path") {
      val innerStruct = SimpleStruct(persistentMapOf("key" to SimplePrimitive("value")))
      val listWithStruct = SimpleList(persistentListOf(innerStruct))
      listWithStruct.structAt("/0")?.stringAt("/key") shouldBe "value"
    }

    test("listAt with string path") {
      val innerList = SimpleList(persistentListOf(SimplePrimitive("x")))
      val listWithList = SimpleList(persistentListOf(innerList))
      listWithList.listAt("/0")?.stringAt("/0") shouldBe "x"
    }

    test("invalid path throws IllegalArgumentException") {
      shouldThrow<IllegalArgumentException> { list.stringAt("..invalid") }
    }

    test("out-of-range index throws for string path") {
      shouldThrow<IndexOutOfBoundsException> { list.stringAt("/99") }
    }
  }

  testSuite("Nested access patterns") {
    test("nested struct access") {
      val inner = SimpleStruct(persistentMapOf("age" to SimplePrimitive(30), "active" to SimplePrimitive(true)))
      val outer = SimpleStruct(persistentMapOf("user" to inner))

      outer.longAt("/user/age") shouldBe 30L
      outer.booleanAt("/user/active") shouldBe true
    }

    test("nested list access") {
      val innerList = SimpleList(persistentListOf(SimplePrimitive("first"), SimplePrimitive("second")))
      val outer = SimpleStruct(persistentMapOf("items" to innerList))

      outer.listAt("/items")?.stringAt("/0") shouldBe "first"
      outer.stringAt("/items/1") shouldBe "second"
    }

    test("deeply nested access") {
      val innermost = SimpleStruct(persistentMapOf("value" to SimplePrimitive("deep")))
      val middle = SimpleStruct(persistentMapOf("nested" to innermost))
      val outer = SimpleStruct(persistentMapOf("level1" to middle))

      outer.structAt("/level1/nested")?.stringAt("/value") shouldBe "deep"
      outer.stringAt("/level1/nested/value") shouldBe "deep"
    }
  }
}
