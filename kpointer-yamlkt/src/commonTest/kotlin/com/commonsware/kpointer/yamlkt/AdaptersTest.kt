package com.commonsware.kpointer.yamlkt

import com.commonsware.kpointer.adapter.SimplePrimitive
import com.commonsware.kpointer.yamlkt.toYamlElement as kpaToYamlElement
import de.infix.testBalloon.framework.core.testSuite
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.matchers.types.shouldBeSameInstanceAs
import net.mamoe.yamlkt.YamlElement
import net.mamoe.yamlkt.YamlList
import net.mamoe.yamlkt.YamlLiteral
import net.mamoe.yamlkt.YamlMap
import net.mamoe.yamlkt.YamlNull
import net.mamoe.yamlkt.toYamlElement

val AdaptersSuite by testSuite {
  testSuite("YamlMapAdapter") {
    val adapter = YamlMapAdapter(YamlMap(mapOf<String?, Any?>("key" to "value")))

    test("get returns non-null for present key") { adapter.get("key").shouldBeInstanceOf<YamlPrimitiveAdapter>() }

    test("get returns null for absent key") { adapter.get("missing") shouldBe null }

    test("contains returns true for present key") { adapter.contains("key") shouldBe true }

    test("contains returns false for absent key") { adapter.contains("missing") shouldBe false }

    test("keys returns all literal keys") {
      val twoKey = YamlMapAdapter(YamlMap(mapOf<String?, Any?>("a" to 1, "b" to 2)))

      twoKey.keys shouldBe setOf("a", "b")
    }

    test("toMap returns a snapshot with all literal entries") {
      val twoKey = YamlMapAdapter(YamlMap(mapOf<String?, Any?>("a" to 1, "b" to 2)))

      twoKey.toMap().keys shouldBe setOf("a", "b")
    }

    test("factory is YamlElementFactory") { adapter.factory shouldBeSameInstanceAs YamlElementFactory }
  }

  testSuite("YamlListAdapter") {
    val adapter = YamlListAdapter(YamlList(listOf<Any?>(1, 2, 3).map { it.toYamlElementForTest() }))

    test("size returns element count") { adapter.size shouldBe 3 }

    test("get returns wrapped element") { adapter.get(0).shouldBeInstanceOf<YamlPrimitiveAdapter>() }

    test("toList returns a snapshot of wrapped elements") { adapter.toList().size shouldBe 3 }

    test("factory is YamlElementFactory") { adapter.factory shouldBeSameInstanceAs YamlElementFactory }
  }

  testSuite("YamlElementFactory") {
    test("String.toPrimitive wraps as YamlLiteral") {
      with(YamlElementFactory) {
        val p = "hello".toPrimitive() as YamlPrimitiveAdapter
        (p.backing as YamlLiteral).content shouldBe "hello"
      }
    }

    test("Boolean.toPrimitive wraps as YamlLiteral 'true'") {
      with(YamlElementFactory) {
        val p = true.toPrimitive() as YamlPrimitiveAdapter
        (p.backing as YamlLiteral).content shouldBe "true"
      }
    }

    test("Int.toPrimitive wraps numeric content") {
      with(YamlElementFactory) {
        val p = 42.toPrimitive() as YamlPrimitiveAdapter
        (p.backing as YamlLiteral).content shouldBe "42"
      }
    }

    test("Long.toPrimitive wraps numeric content") {
      with(YamlElementFactory) {
        val p = 99L.toPrimitive() as YamlPrimitiveAdapter
        (p.backing as YamlLiteral).content shouldBe "99"
      }
    }

    test("Float.toPrimitive wraps numeric content") {
      with(YamlElementFactory) {
        val p = 1.5f.toPrimitive() as YamlPrimitiveAdapter
        (p.backing as YamlLiteral).content shouldBe "1.5"
      }
    }

    test("Double.toPrimitive wraps numeric content") {
      with(YamlElementFactory) {
        val p = 3.14.toPrimitive() as YamlPrimitiveAdapter
        (p.backing as YamlLiteral).content shouldBe "3.14"
      }
    }

    test("nullPrimitive is YamlNull") {
      val p = YamlElementFactory.nullPrimitive as YamlPrimitiveAdapter
      p.backing shouldBeSameInstanceAs YamlNull
    }

    test("withMap rebuilds a YamlMap") {
      val struct = YamlElementFactory.withMap(mapOf("x" to YamlPrimitiveAdapter(YamlLiteral("y")))) as YamlMapAdapter
      struct.backing.shouldBeInstanceOf<YamlMap>()
      struct.get("x").shouldBeInstanceOf<YamlPrimitiveAdapter>()
    }

    test("withList rebuilds a YamlList") {
      val list =
        YamlElementFactory.withList(
          listOf(YamlPrimitiveAdapter(YamlLiteral("a")), YamlPrimitiveAdapter(YamlLiteral("b")))
        ) as YamlListAdapter
      list.backing.shouldBeInstanceOf<YamlList>()
      list.size shouldBe 2
    }
  }

  testSuite("YamlElement.toKpaElement") {
    test("wraps YamlMap as YamlMapAdapter") {
      val ymap = YamlMap(mapOf<String?, Any?>("k" to "v"))

      ymap.toKpaElement().shouldBeInstanceOf<YamlMapAdapter>()
    }

    test("wraps YamlList as YamlListAdapter") {
      val ylist = YamlList(emptyList())

      ylist.toKpaElement().shouldBeInstanceOf<YamlListAdapter>()
    }

    test("wraps YamlLiteral as YamlPrimitiveAdapter") {
      val lit = YamlLiteral("x")

      lit.toKpaElement().shouldBeInstanceOf<YamlPrimitiveAdapter>()
    }

    test("wraps YamlNull as YamlPrimitiveAdapter") {
      YamlNull.toKpaElement().shouldBeInstanceOf<YamlPrimitiveAdapter>()
    }
  }

  testSuite("KpaElement.toYamlElement") {
    test("returns backing for YamlMapAdapter") {
      val ymap = YamlMap(mapOf<String?, Any?>("k" to "v"))
      val adapter = YamlMapAdapter(ymap)

      adapter.toYamlElement() shouldBeSameInstanceAs ymap
    }

    test("returns backing for YamlListAdapter") {
      val ylist = YamlList(emptyList())
      val adapter = YamlListAdapter(ylist)

      adapter.toYamlElement() shouldBeSameInstanceAs ylist
    }

    test("returns backing for YamlPrimitiveAdapter") {
      val lit = YamlLiteral("x")
      val adapter = YamlPrimitiveAdapter(lit)

      adapter.toYamlElement() shouldBeSameInstanceAs lit
    }

    test("throws for non-yamlkt KpaElement") {
      shouldThrow<IllegalStateException> { SimplePrimitive("x").kpaToYamlElement() }
    }
  }

  testSuite("YamlMap.asKpaStruct / YamlList.asKpaList") {
    test("YamlMap.asKpaStruct wraps in YamlMapAdapter") {
      val ymap = YamlMap(mapOf<String?, Any?>("k" to "v"))

      ymap.asKpaStruct().backing shouldBeSameInstanceAs ymap
    }

    test("YamlList.asKpaList wraps in YamlListAdapter") {
      val ylist = YamlList(emptyList())

      ylist.asKpaList().backing shouldBeSameInstanceAs ylist
    }
  }
}

// Helper kept private to the test file; converts a plain Kotlin Any to its YamlElement form
// using YamlKt's own toYamlElement() (not the adapter conversion).
private fun Any?.toYamlElementForTest(): YamlElement? =
  when (this) {
    null -> YamlNull
    is YamlElement -> this
    is String -> YamlLiteral(this)
    is Double -> YamlLiteral(this.toString())
    is Float -> YamlLiteral(this.toString())
    is Int -> YamlLiteral(this.toString())
    is Long -> YamlLiteral(this.toString())
    is Byte -> YamlLiteral(this.toString())
    is Short -> YamlLiteral(this.toString())
    is Char -> YamlLiteral(this.toString())
    is Boolean -> YamlLiteral(this.toString())
    is Array<*> -> YamlList(this.map { it.toYamlElement() })
    is ByteArray -> YamlList(this.map { it.toYamlElement() })
    is IntArray -> YamlList(this.map { it.toYamlElement() })
    is ShortArray -> YamlList(this.map { it.toYamlElement() })
    is LongArray -> YamlList(this.map { it.toYamlElement() })
    is FloatArray -> YamlList(this.map { it.toYamlElement() })
    is DoubleArray -> YamlList(this.map { it.toYamlElement() })
    is CharArray -> YamlList(this.map { it.toYamlElement() })
    is BooleanArray -> YamlList(this.map { it.toYamlElement() })
    is Map<*, *> -> {
      val map = LinkedHashMap<YamlElement, YamlElement>(this.size)
      for ((key, value) in this) {
        map[key.toYamlElement()] = value.toYamlElement()
      }
      YamlMap(map)
    }

    is List<*> -> YamlList(this.map { it.toYamlElement() })
    else -> null
  }
