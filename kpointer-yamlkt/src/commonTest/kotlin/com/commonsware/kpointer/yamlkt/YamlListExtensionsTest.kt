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

import com.commonsware.kpointer.KPointer
import de.infix.testBalloon.framework.core.testSuite
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import net.mamoe.yamlkt.Yaml
import net.mamoe.yamlkt.YamlList
import net.mamoe.yamlkt.YamlLiteral
import net.mamoe.yamlkt.YamlNull

private val sampleYaml =
  """
  - first
  - ~
  - { k: v }
  - [10, 20, 30]
  """
    .trimIndent()

val YamlListExtensionsSuite by testSuite {
  val parsed: YamlList = Yaml.decodeYamlListFromString(sampleYaml)

  test("root pointer returns the receiver") {
    (parsed.elementAt(KPointer.ROOT) as YamlList) shouldBeSameInstanceAs parsed
  }

  test("index-addressed primitive") { (parsed.elementAt(KPointer.from("/0")) as YamlLiteral).content shouldBe "first" }

  test("index-addressed null") { parsed.elementAt(KPointer.from("/1")) shouldBe YamlNull }

  test("nested-map key inside list") { (parsed.elementAt(KPointer.from("/2/k")) as YamlLiteral).content shouldBe "v" }

  test("nested-list index inside list") {
    (parsed.elementAt(KPointer.from("/3/1")) as YamlLiteral).content shouldBe "20"
  }

  test("out-of-bounds returns false via contains") { (KPointer.from("/99") in parsed) shouldBe false }
}
