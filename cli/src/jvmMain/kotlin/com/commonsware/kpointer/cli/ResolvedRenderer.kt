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

package com.commonsware.kpointer.cli

import com.commonsware.kpointer.adapter.KpaElement
import com.commonsware.kpointer.adapter.KpaList
import com.commonsware.kpointer.adapter.KpaPrimitive
import com.commonsware.kpointer.adapter.KpaStruct
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Renders resolved [KpaElement] values as a human-readable string or a canonical JSON model. */
internal object ResolvedRenderer {
  /**
   * Returns a human-readable string for [element].
   *
   * For [KpaPrimitive] values this is [KpaPrimitive.renderedString]; for containers it is the compact JSON
   * representation of the container, with string values quoted.
   *
   * @param element The element to render.
   * @return A human-readable string representation.
   */
  fun renderHuman(element: KpaElement): String =
    when (element) {
      is KpaPrimitive -> element.renderedString()
      is KpaStruct -> buildJsonObject { element.toMap().forEach { (k, v) -> put(k, jsonValue(v)) } }.toString()
      is KpaList -> buildJsonArray { element.toList().forEach { add(jsonValue(it)) } }.toString()
      else -> error("Unexpected KpaElement type: ${element::class.simpleName}")
    }

  /**
   * Returns the canonical `{ "kind", "value" }` JSON model for [element].
   *
   * The model is adapter-neutral: JSON, YAML, and HTML/XML resolutions that are semantically equal produce identical
   * models. The `kind` field is one of `struct`, `list`, `string`, `number`, `boolean`, or `null`.
   *
   * @param element The element to model.
   * @return A [JsonElement] with `"kind"` and `"value"` fields.
   */
  fun renderModel(element: KpaElement): JsonElement =
    when (element) {
      is KpaPrimitive -> {
        val bool = element.booleanOrNull
        val str = element.stringOrNull
        val long = element.longOrNull
        val double = element.doubleOrNull

        when {
          element.isNull ->
            buildJsonObject {
              put("kind", "null")
              put("value", JsonNull)
            }
          bool != null ->
            buildJsonObject {
              put("kind", "boolean")
              put("value", bool)
            }
          str != null ->
            buildJsonObject {
              put("kind", "string")
              put("value", str)
            }
          long != null ->
            buildJsonObject {
              put("kind", "number")
              put("value", long)
            }
          double != null ->
            buildJsonObject {
              put("kind", "number")
              put("value", double)
            }
          else -> error("Unexpected KpaPrimitive: not null, boolean, string, or number")
        }
      }
      is KpaStruct ->
        buildJsonObject {
          put("kind", "struct")
          put("value", buildJsonObject { element.toMap().forEach { (k, v) -> put(k, renderModel(v)) } })
        }
      is KpaList ->
        buildJsonObject {
          put("kind", "list")
          put("value", buildJsonArray { element.toList().forEach { add(renderModel(it)) } })
        }
      else -> error("Unexpected KpaElement type: ${element::class.simpleName}")
    }

  private fun jsonValue(element: KpaElement): JsonElement =
    when (element) {
      is KpaPrimitive -> {
        val bool = element.booleanOrNull
        val str = element.stringOrNull
        val long = element.longOrNull
        val double = element.doubleOrNull

        when {
          element.isNull -> JsonNull
          bool != null -> JsonPrimitive(bool)
          str != null -> JsonPrimitive(str)
          long != null -> JsonPrimitive(long)
          double != null -> JsonPrimitive(double)
          else -> error("Unexpected KpaPrimitive: not null, boolean, string, or number")
        }
      }
      is KpaStruct -> buildJsonObject { element.toMap().forEach { (k, v) -> put(k, jsonValue(v)) } }
      is KpaList -> buildJsonArray { element.toList().forEach { add(jsonValue(it)) } }
      else -> error("Unexpected KpaElement type: ${element::class.simpleName}")
    }
}
