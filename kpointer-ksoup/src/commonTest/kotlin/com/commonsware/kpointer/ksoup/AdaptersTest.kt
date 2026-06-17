package com.commonsware.kpointer.ksoup

import com.commonsware.kpointer.adapter.KpaList
import com.commonsware.kpointer.adapter.SimpleElementFactory
import com.fleeksoft.ksoup.Ksoup
import com.fleeksoft.ksoup.nodes.Attribute
import com.fleeksoft.ksoup.nodes.Element
import de.infix.testBalloon.framework.core.testSuite
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.matchers.types.shouldBeSameInstanceAs

val AdaptersSuite by testSuite {
  testSuite("KsoupAttributeAdapter") {
    val adapter = KsoupAttributeAdapter(Attribute("goo", "baz"))

    test("isString is true") { adapter.isString shouldBe true }

    test("isBoolean is false") { adapter.isBoolean shouldBe false }

    test("isNumber is false") { adapter.isNumber shouldBe false }

    test("isNull is false") { adapter.isNull shouldBe false }

    test("stringOrNull returns the attribute value") { adapter.stringOrNull shouldBe "baz" }

    test("booleanOrNull is null") { adapter.booleanOrNull shouldBe null }

    test("doubleOrNull is null") { adapter.doubleOrNull shouldBe null }

    test("longOrNull is null") { adapter.longOrNull shouldBe null }

    test("renderedString returns the attribute value") { adapter.renderedString() shouldBe "baz" }

    test("renderedString returns empty string for a null value") {
      KsoupAttributeAdapter(Attribute("x", null)).renderedString() shouldBe ""
    }
  }

  testSuite("KsoupElementAdapter") {
    val doc = Ksoup.parseXml("<foo><bar goo=\"baz\"/></foo>")
    val foo = doc.child(0)
    val adapter = KsoupElementAdapter(foo)

    test("keys lists the child tag name") { adapter.keys shouldBe setOf("bar") }

    test("get on a single child returns a struct") { adapter.get("bar").shouldBeInstanceOf<KsoupElementAdapter>() }

    test("contains is true for a present key") { adapter.contains("bar") shouldBe true }

    test("contains is false for an absent key") { adapter.contains("nope") shouldBe false }

    test("get on an absent key is null") { adapter.get("nope") shouldBe null }

    test("get on an attribute returns a primitive") {
      KsoupElementAdapter(foo.child(0)).get("goo").shouldBeInstanceOf<KsoupAttributeAdapter>()
    }

    test("toMap contains the child key") { KsoupElementAdapter(foo).toMap().keys shouldBe setOf("bar") }

    test("factory is SimpleElementFactory") { adapter.factory shouldBeSameInstanceAs SimpleElementFactory }
  }

  testSuite("repeated child tags") {
    val doc = Ksoup.parseXml("<list><item/><item/></list>")
    val adapter = KsoupElementAdapter(doc.child(0))

    test("a repeated tag resolves to a list") { adapter.get("item").shouldBeInstanceOf<KsoupElementListAdapter>() }

    test("the list size matches the count of repeated children") {
      (adapter.get("item") as KsoupElementListAdapter).size shouldBe 2
    }

    test("a list element is a struct") {
      (adapter.get("item") as KpaList).get(0).shouldBeInstanceOf<KsoupElementAdapter>()
    }

    test("toList returns one struct per repeated child") {
      (adapter.get("item") as KsoupElementListAdapter).toList().size shouldBe 2
    }

    test("the list factory is SimpleElementFactory") {
      (adapter.get("item") as KsoupElementListAdapter).factory shouldBeSameInstanceAs SimpleElementFactory
    }
  }

  testSuite("attribute wins over a like-named child") {
    val doc = Ksoup.parseXml("<foo bar=\"x\"><bar/></foo>")
    val adapter = KsoupElementAdapter(doc.child(0))

    test("the clashing key resolves to the attribute") {
      adapter.get("bar").shouldBeInstanceOf<KsoupAttributeAdapter>()
    }
  }

  testSuite("internal attributes are excluded") {
    val element = Element("foo")

    test("an internal attribute does not appear in keys") {
      element.attributes().put("/internal", "x")
      element.attributes().put("real", "y")

      KsoupElementAdapter(element).keys shouldBe setOf("real")
    }
  }
}
