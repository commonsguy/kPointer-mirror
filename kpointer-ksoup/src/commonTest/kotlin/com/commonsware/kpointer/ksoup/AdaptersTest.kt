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

  testSuite("KsoupTextAdapter") {
    val adapter = KsoupTextAdapter("some derived text")

    test("isString is true") { adapter.isString shouldBe true }

    test("isBoolean is false") { adapter.isBoolean shouldBe false }

    test("isNumber is false") { adapter.isNumber shouldBe false }

    test("isNull is false") { adapter.isNull shouldBe false }

    test("stringOrNull returns the backing text") { adapter.stringOrNull shouldBe "some derived text" }

    test("booleanOrNull is null") { adapter.booleanOrNull shouldBe null }

    test("doubleOrNull is null") { adapter.doubleOrNull shouldBe null }

    test("longOrNull is null") { adapter.longOrNull shouldBe null }

    test("renderedString returns the backing text") { adapter.renderedString() shouldBe "some derived text" }
  }

  testSuite("KsoupElementAdapter") {
    val doc = Ksoup.parseXml("<foo><bar goo=\"baz\"/></foo>")
    val foo = doc.child(0)
    val adapter = KsoupElementAdapter(foo)

    test("keys lists the child tag name") { adapter.keys shouldBe setOf("bar") }

    val p = Ksoup.parseXml("<p>Hello <b>there</b> now!</p>").child(0)
    val pAdapter = KsoupElementAdapter(p)

    test("get =ownText returns a text primitive with ownText()") {
      pAdapter.get("=ownText").shouldBeInstanceOf<KsoupTextAdapter>().backing shouldBe p.ownText()
    }

    test("get =text returns a text primitive with text()") {
      pAdapter.get("=text").shouldBeInstanceOf<KsoupTextAdapter>().backing shouldBe p.text()
    }

    test("get =wholeText returns a text primitive with wholeText()") {
      pAdapter.get("=wholeText").shouldBeInstanceOf<KsoupTextAdapter>().backing shouldBe p.wholeText()
    }

    test("get =wholeOwnText returns a text primitive with wholeOwnText()") {
      pAdapter.get("=wholeOwnText").shouldBeInstanceOf<KsoupTextAdapter>().backing shouldBe p.wholeOwnText()
    }

    test("get =html returns a text primitive with html()") {
      pAdapter.get("=html").shouldBeInstanceOf<KsoupTextAdapter>().backing shouldBe p.html()
    }

    test("get =outerHtml returns a text primitive with outerHtml()") {
      pAdapter.get("=outerHtml").shouldBeInstanceOf<KsoupTextAdapter>().backing shouldBe p.outerHtml()
    }

    test("contains is true for the =outerHtml accessor") { pAdapter.contains("=outerHtml") shouldBe true }

    test("contains is true for a reserved text accessor") { pAdapter.contains("=text") shouldBe true }

    test("keys excludes the reserved text accessors") { pAdapter.keys shouldBe setOf("b") }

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

  testSuite("=child: disambiguation") {
    val clashDoc = Ksoup.parseXml("<foo bar=\"attrval\"><bar baz=\"x\"/></foo>")
    val clash = KsoupElementAdapter(clashDoc.child(0))
    val repeatDoc = Ksoup.parseXml("<foo bar=\"attrval\"><bar/><bar/></foo>")
    val repeat = KsoupElementAdapter(repeatDoc.child(0))

    test("plain key still returns the attribute on a clash") {
      clash.get("bar").shouldBeInstanceOf<KsoupAttributeAdapter>()
    }

    test("=child: returns the shadowed child element") {
      clash.get("=child:bar").shouldBeInstanceOf<KsoupElementAdapter>()
    }

    test("=child: returns a list for repeated shadowed children") {
      repeat.get("=child:bar").shouldBeInstanceOf<KsoupElementListAdapter>()
    }

    test("=child: returns null for an absent child") { clash.get("=child:nope") shouldBe null }

    test("contains =child: is true when the child is present") { clash.contains("=child:bar") shouldBe true }

    test("contains =child: is false when the child is absent") { clash.contains("=child:nope") shouldBe false }

    test("keys excludes =child: entries") { clash.keys shouldBe setOf("bar") }
  }

  testSuite("=children: shape-stable list") {
    val clashDoc = Ksoup.parseXml("<foo bar=\"attrval\"><bar baz=\"x\"/></foo>")
    val clash = KsoupElementAdapter(clashDoc.child(0))
    val repeatDoc = Ksoup.parseXml("<foo><bar/><bar/></foo>")
    val repeat = KsoupElementAdapter(repeatDoc.child(0))

    test("=children: returns a single-element list for one match") {
      clash.get("=children:bar").shouldBeInstanceOf<KsoupElementListAdapter>().size shouldBe 1
    }

    test("=children: returns an N-element list for repeated matches") {
      repeat.get("=children:bar").shouldBeInstanceOf<KsoupElementListAdapter>().size shouldBe 2
    }

    test("=children: returns null for an absent child") { clash.get("=children:nope") shouldBe null }

    test("=children: ignores a like-named attribute") {
      (clash.get("=children:bar") as KsoupElementListAdapter).get(0).shouldBeInstanceOf<KsoupElementAdapter>()
    }

    test("contains =children: is true when the child is present") { clash.contains("=children:bar") shouldBe true }

    test("contains =children: is false when the child is absent") { clash.contains("=children:nope") shouldBe false }

    test("keys excludes =children: entries") { clash.keys shouldBe setOf("bar") }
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
