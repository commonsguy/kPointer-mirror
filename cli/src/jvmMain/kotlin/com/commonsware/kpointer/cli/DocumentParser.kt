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
import com.commonsware.kpointer.ksoup.asKpaStruct
import com.commonsware.kpointer.kxs.toKpaElement
import com.commonsware.kpointer.yamlkt.toKpaElement
import com.fleeksoft.ksoup.Ksoup
import kotlinx.serialization.json.Json
import net.mamoe.yamlkt.Yaml

/** Parses raw document text into a [KpaElement] root using the adapter for the given [DocumentFormat]. */
internal object DocumentParser {
  /**
   * Parses [text] using the adapter library for [format] and returns the root [KpaElement].
   *
   * Any native parse exception from the adapter library propagates without wrapping; callers are responsible for
   * classifying it as the appropriate outcome.
   *
   * @param format The document format that selects the adapter library.
   * @param text The raw document text to parse.
   * @return The root [KpaElement] produced by the adapter.
   */
  fun parse(format: DocumentFormat, text: String): KpaElement =
    when (format) {
      DocumentFormat.HTML -> Ksoup.parse(text).asKpaStruct()
      DocumentFormat.JSON -> Json.parseToJsonElement(text).toKpaElement()
      DocumentFormat.XML -> Ksoup.parseXml(text).asKpaStruct()
      DocumentFormat.YAML -> Yaml.decodeYamlFromString(text).toKpaElement()
    }
}
