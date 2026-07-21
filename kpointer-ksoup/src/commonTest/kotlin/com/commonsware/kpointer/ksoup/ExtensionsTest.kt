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

    test("a trailing =text segment returns a text primitive") {
      val pDoc = Ksoup.parseXml("<p>Hello <b>there</b> now!</p>")

      pDoc.elementAt("/p/=text").shouldBeInstanceOf<KsoupTextAdapter>().backing shouldBe pDoc.child(0).text()
    }
  }

  testSuite("KPointer.fromJsPath resolution") {
    val doc = Ksoup.parseXml(xml)

    test("dot-separated element path resolves the same as the equivalent RFC 6901 pointer") {
      val viaJsPath = doc.elementAt(KPointer.fromJsPath("foo.bar")).shouldBeInstanceOf<KsoupElementAdapter>()
      val viaRfc6901 = doc.elementAt(KPointer.from("/foo/bar")).shouldBeInstanceOf<KsoupElementAdapter>()

      viaJsPath.backing shouldBe viaRfc6901.backing
    }
    test("dot-separated attribute path resolves the same as the equivalent RFC 6901 pointer") {
      val viaJsPath = doc.elementAt(KPointer.fromJsPath("foo.bar.goo")).shouldBeInstanceOf<KsoupAttributeAdapter>()
      val viaRfc6901 = doc.elementAt(KPointer.from("/foo/bar/goo")).shouldBeInstanceOf<KsoupAttributeAdapter>()

      viaJsPath.backing shouldBe viaRfc6901.backing
    }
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

    val textDoc = Ksoup.parseXml("<p>Hello <b>there</b> now!</p>")

    test("textAt returns text() of the element") { textDoc.textAt("/p") shouldBe textDoc.elementNodeAt("/p")?.text() }

    test("ownTextAt returns ownText() of the element") {
      textDoc.ownTextAt("/p") shouldBe textDoc.elementNodeAt("/p")?.ownText()
    }

    test("wholeTextAt returns wholeText() of the element") {
      textDoc.wholeTextAt("/p") shouldBe textDoc.elementNodeAt("/p")?.wholeText()
    }

    test("wholeOwnTextAt returns wholeOwnText() of the element") {
      textDoc.wholeOwnTextAt("/p") shouldBe textDoc.elementNodeAt("/p")?.wholeOwnText()
    }

    test("htmlAt returns html() of the element") { textDoc.htmlAt("/p") shouldBe textDoc.elementNodeAt("/p")?.html() }

    test("outerHtmlAt returns outerHtml() of the element") {
      textDoc.outerHtmlAt("/p") shouldBe textDoc.elementNodeAt("/p")?.outerHtml()
    }

    test("textAt returns null for an attribute path") {
      Ksoup.parseXml("<foo bar=\"x\"/>").textAt("/foo/bar") shouldBe null
    }

    test("textAt returns null for an absent path") { textDoc.textAt("/nope") shouldBe null }

    test("ownTextAt returns null for an absent path") { textDoc.ownTextAt("/nope") shouldBe null }

    test("wholeTextAt returns null for an absent path") { textDoc.wholeTextAt("/nope") shouldBe null }

    test("wholeOwnTextAt returns null for an absent path") { textDoc.wholeOwnTextAt("/nope") shouldBe null }

    test("htmlAt returns null for an absent path") { textDoc.htmlAt("/nope") shouldBe null }

    test("outerHtmlAt returns null for an absent path") { textDoc.outerHtmlAt("/nope") shouldBe null }
  }

  testSuite("native convenience accessors") {
    val doc = Ksoup.parseXml(xml)

    test("elementNodeAt returns the underlying element") { doc.elementNodeAt("/foo/bar")?.tagName() shouldBe "bar" }

    test("elementNodeAt returns null for an attribute path") { doc.elementNodeAt("/foo/bar/goo") shouldBe null }

    test("attributeAt returns the attribute value") { doc.attributeAt("/foo/bar/goo") shouldBe "baz" }

    test("attributeAt returns null for an element path") { doc.attributeAt("/foo/bar") shouldBe null }
  }
}
