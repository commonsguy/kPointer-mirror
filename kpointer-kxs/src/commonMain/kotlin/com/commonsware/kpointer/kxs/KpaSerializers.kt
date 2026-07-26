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

@file:Suppress("LibraryEntitiesShouldNotBePublic")

package com.commonsware.kpointer.kxs

import com.commonsware.kpointer.adapter.KpaPrimitive
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

/**
 * Converts this backing-neutral [KpaPrimitive] to a kotlinx [JsonPrimitive], using only the typed accessors.
 *
 * Never uses [toJsonElement], since that requires a kxs backing and would throw for a primitive from another adapter
 * (e.g. [com.commonsware.kpointer.adapter.SimplePrimitive]). [KpaPrimitive.longOrNull] is checked before
 * [KpaPrimitive.doubleOrNull] so an integral value encodes without a decimal point.
 *
 * @return The equivalent [JsonPrimitive], or [JsonNull] if [KpaPrimitive.isNull].
 * @throws SerializationException if this primitive matches none of the typed states.
 */
internal fun KpaPrimitive.toJsonPrimitive(): JsonPrimitive =
  when {
    isNull -> JsonNull
    isString -> JsonPrimitive(stringOrNull)
    isBoolean -> JsonPrimitive(booleanOrNull)
    isNumber -> JsonPrimitive(longOrNull ?: doubleOrNull)
    else -> throw SerializationException("KpaPrimitive matches none of isString/isBoolean/isNumber/isNull")
  }

/**
 * Bridges a backing-neutral [KpaPrimitive] to a kotlinx JSON primitive, for use with `@Serializable(with = ...)`.
 *
 * Delegates to [JsonPrimitive.serializer], which requires a [kotlinx.serialization.json.Json] format (a
 * [kotlinx.serialization.json.JsonEncoder] / [kotlinx.serialization.json.JsonDecoder]) and throws for any other format.
 * Decoding produces a [JsonPrimitiveAdapter] wrapping the decoded [JsonPrimitive].
 */
public object KpaPrimitiveSerializer : KSerializer<KpaPrimitive> {
  override val descriptor: SerialDescriptor = JsonPrimitive.serializer().descriptor

  override fun serialize(encoder: Encoder, value: KpaPrimitive) {
    encoder.encodeSerializableValue(JsonPrimitive.serializer(), value.toJsonPrimitive())
  }

  override fun deserialize(decoder: Decoder): KpaPrimitive =
    JsonPrimitiveAdapter(decoder.decodeSerializableValue(JsonPrimitive.serializer()))
}
