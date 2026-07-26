package com.commonsware.kpointer.kxs

import com.commonsware.kpointer.adapter.KpaPrimitive
import com.commonsware.kpointer.adapter.SimplePrimitive
import de.infix.testBalloon.framework.core.testSuite
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.put

private class BlankPrimitive : KpaPrimitive {
  override val isString: Boolean = false
  override val isBoolean: Boolean = false
  override val isNumber: Boolean = false
  override val isNull: Boolean = false
  override val stringOrNull: String? = null
  override val booleanOrNull: Boolean? = null
  override val doubleOrNull: Double? = null
  override val longOrNull: Long? = null

  override fun renderedString(): String = "blank"
}

@Serializable
private class Holder(val series: Map<String, List<@Serializable(with = KpaPrimitiveSerializer::class) KpaPrimitive>>)

val KpaSerializersSuite by testSuite {
  testSuite("KpaPrimitiveSerializer encode") {
    test("string primitive encodes to a JSON string") {
      Json.encodeToJsonElement(KpaPrimitiveSerializer, SimplePrimitive("hello")) shouldBe JsonPrimitive("hello")
    }

    test("boolean primitive encodes to a JSON boolean") {
      Json.encodeToJsonElement(KpaPrimitiveSerializer, SimplePrimitive(true)) shouldBe JsonPrimitive(true)
    }

    test("integral number primitive encodes without a decimal point") {
      val encoded = Json.encodeToJsonElement(KpaPrimitiveSerializer, SimplePrimitive(28L))

      encoded shouldBe JsonPrimitive(28L)
      (encoded as JsonPrimitive).content shouldBe "28"
    }

    test("non-integral number primitive encodes as a decimal") {
      Json.encodeToJsonElement(KpaPrimitiveSerializer, SimplePrimitive(1.5)) shouldBe JsonPrimitive(1.5)
    }

    test("null primitive encodes to JSON null") {
      Json.encodeToJsonElement(KpaPrimitiveSerializer, SimplePrimitive(null)) shouldBe JsonNull
    }

    test("a primitive matching none of the typed states throws") {
      shouldThrow<SerializationException> { Json.encodeToJsonElement(KpaPrimitiveSerializer, BlankPrimitive()) }
    }
  }

  testSuite("KpaPrimitiveSerializer decode") {
    test("JSON string decodes to a string primitive") {
      val decoded = Json.decodeFromJsonElement(KpaPrimitiveSerializer, JsonPrimitive("hello"))

      decoded.isString shouldBe true
      decoded.stringOrNull shouldBe "hello"
    }

    test("JSON number decodes to a number primitive") {
      val decoded = Json.decodeFromJsonElement(KpaPrimitiveSerializer, JsonPrimitive(28))

      decoded.isNumber shouldBe true
      decoded.longOrNull shouldBe 28L
    }

    test("JSON null decodes to a null primitive") {
      val decoded = Json.decodeFromJsonElement(KpaPrimitiveSerializer, JsonNull)

      decoded.isNull shouldBe true
    }
  }

  testSuite("KpaPrimitiveSerializer end-to-end through a default Json") {
    test("a holder with KpaPrimitive series values encodes to the expected JsonObject") {
      val holder = Holder(series = mapOf("x" to listOf(SimplePrimitive(28L), SimplePrimitive("y"))))

      val expected = buildJsonObject {
        put(
          "series",
          buildJsonObject {
            put(
              "x",
              buildJsonArray {
                add(JsonPrimitive(28L))
                add(JsonPrimitive("y"))
              },
            )
          },
        )
      }

      Json.encodeToJsonElement(holder) shouldBe expected
    }
  }
}
