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

/**
 * Document formats supported by [DocumentParser].
 *
 * Members are sorted alphabetically and map to the adapter library used to parse each format.
 */
internal enum class DocumentFormat {
  HTML,
  JSON,
  XML,
  YAML;

  companion object {
    /**
     * Infers a [DocumentFormat] from a file-extension string (without the leading dot), case-insensitively.
     *
     * @param ext The extension to match (e.g. `"json"`, `"yml"`).
     * @return The matching [DocumentFormat], or `null` if the extension is unrecognized.
     */
    fun fromExtension(ext: String): DocumentFormat? =
      when (ext.lowercase()) {
        "htm",
        "html" -> HTML
        "json" -> JSON
        "xml" -> XML
        "yaml",
        "yml" -> YAML
        else -> null
      }
  }
}
