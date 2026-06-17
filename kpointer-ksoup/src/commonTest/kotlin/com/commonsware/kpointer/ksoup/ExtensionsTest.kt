package com.commonsware.kpointer.ksoup

import com.commonsware.kpointer.KPointer
import com.fleeksoft.ksoup.Ksoup
import de.infix.testBalloon.framework.core.testSuite
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

val ExtensionsSuite by testSuite {
  val xml = "<foo><bar goo=\"baz\"/></foo>"

  testSuite("asKpaStruct") {
    test("wraps an element as a KsoupElementAdapter") {
      Ksoup.parseXml(xml).asKpaStruct().shouldBeInstanceOf<KsoupElementAdapter>()
    }
  }

  testSuite("elementAt") {
    val doc = Ksoup.parseXml(xml)

    test("the root pointer returns the receiver struct") {
      doc.elementAt(KPointer.ROOT).shouldBeInstanceOf<KsoupElementAdapter>()
    }

    test("a child element path returns a struct") {
      doc.elementAt("/foo/bar").shouldBeInstanceOf<KsoupElementAdapter>()
    }

    test("an attribute path returns a primitive") {
      doc.elementAt("/foo/bar/goo").shouldBeInstanceOf<KsoupAttributeAdapter>()
    }

    test("an absent path returns null") { doc.elementAt("/foo/nope") shouldBe null }
  }

  testSuite("contains") {
    val doc = Ksoup.parseXml(xml)

    test("is true for a present path") { (KPointer.from("/foo/bar") in doc) shouldBe true }

    test("is false for an absent path") { (KPointer.from("/foo/nope") in doc) shouldBe false }
  }

  testSuite("typed accessors") {
    val doc = Ksoup.parseXml(xml)
    val listDoc = Ksoup.parseXml("<list><item/><item/></list>")

    test("structAt returns a struct") { doc.structAt("/foo/bar").shouldBeInstanceOf<KsoupElementAdapter>() }

    test("structAt returns null for an absent path") { doc.structAt("/foo/nope") shouldBe null }

    test("primitiveAt returns a primitive") {
      doc.primitiveAt("/foo/bar/goo").shouldBeInstanceOf<KsoupAttributeAdapter>()
    }

    test("listAt returns a list for a repeated tag") {
      listDoc.listAt("/list/item").shouldBeInstanceOf<KsoupElementListAdapter>()
    }

    test("structAt throws when the value is the wrong type") {
      shouldThrow<IllegalArgumentException> { doc.structAt("/foo/bar/goo") }
    }
  }

  testSuite("native convenience accessors") {
    val doc = Ksoup.parseXml(xml)

    test("elementNodeAt returns the underlying element") { doc.elementNodeAt("/foo/bar")?.tagName() shouldBe "bar" }

    test("elementNodeAt returns null for an attribute path") { doc.elementNodeAt("/foo/bar/goo") shouldBe null }

    test("attributeAt returns the attribute value") { doc.attributeAt("/foo/bar/goo") shouldBe "baz" }

    test("attributeAt returns null for an element path") { doc.attributeAt("/foo/bar") shouldBe null }
  }
}
