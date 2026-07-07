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

import de.infix.testBalloon.framework.core.testSuite
import java.nio.file.Files
import kotlin.io.path.writeText

val MainSuite by testSuite {
  test("main runs with passing conformance fixture without throwing") {
    val dir = Files.createTempDirectory("kpointer-main-test")
    val file = dir.resolve("fixture.json")

    file.writeText(
      """
      {
        "schema": "https://kpointer.commonsware.com/conformance/syntax/parsing.schema.json",
        "version": "0.1.0",
        "cases": [
          {
            "name": "root-pointer",
            "input": "",
            "encoding": "rfc6901",
            "expect": {
              "type": "success",
              "rfc6901": "",
              "fragment": "#",
              "dotNotation": ".",
              "depth": 0,
              "isRoot": true
            }
          }
        ]
      }
      """
        .trimIndent()
    )

    main(arrayOf("conformance", file.toString()))

    dir.toFile().deleteRecursively()
  }
}
