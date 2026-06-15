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

package com.commonsware.kpointer.yamlkt

import de.infix.testBalloon.framework.core.testSuite
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import net.mamoe.yamlkt.YamlElement
import net.mamoe.yamlkt.YamlList
import net.mamoe.yamlkt.YamlLiteral
import net.mamoe.yamlkt.YamlMap

private val compoundKey: YamlList = YamlList(listOf(YamlLiteral("a"), YamlLiteral("b")))

private val mixedMap: YamlMap =
  YamlMap(
    linkedMapOf<YamlElement, YamlElement>(
      YamlLiteral("literal1") to YamlLiteral("v1"),
      compoundKey to YamlLiteral("compoundValue"),
      YamlLiteral("literal2") to YamlLiteral("v2"),
    )
  )

val CompoundKeySuite by testSuite {
  test("keys exposes only literal-keyed entries") { mixedMap.asKpaStruct().keys shouldBe setOf("literal1", "literal2") }

  test("get returns null for a string that does not match any literal key") {
    mixedMap.asKpaStruct().get("a") shouldBe null
  }

  test("contains returns false for a string that matches a compound-keyed entry's element") {
    mixedMap.asKpaStruct().contains("a") shouldBe false
  }

  test("toMap omits compound-keyed entries") {
    val snapshot = mixedMap.asKpaStruct().toMap()

    snapshot.keys shouldBe setOf("literal1", "literal2")
  }

  test("backing remains reachable and retains the compound-keyed entry") {
    val adapter = mixedMap.asKpaStruct()

    adapter.backing.size shouldBe 3
    adapter.backing[compoundKey] shouldNotBe null
  }

  test("mutate drops compound-keyed entries from the result") {
    val mutated = mixedMap.mutate { "/literal1" to "newValue" }

    mutated.size shouldBe 2
    (mutated[YamlLiteral("literal1")] as YamlLiteral).content shouldBe "newValue"
    (mutated[YamlLiteral("literal2")] as YamlLiteral).content shouldBe "v2"
    mutated[compoundKey] shouldBe null
  }
}
