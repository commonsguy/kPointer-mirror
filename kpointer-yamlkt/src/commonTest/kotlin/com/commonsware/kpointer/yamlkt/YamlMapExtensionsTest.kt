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
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import net.mamoe.yamlkt.Yaml
import net.mamoe.yamlkt.YamlLiteral
import net.mamoe.yamlkt.YamlMap
import net.mamoe.yamlkt.YamlNull

private val sampleYaml =
  """
  booleanTrue: true
  booleanFalse: false
  string: hello
  "null": ~
  int: 1337
  float: 3.14159
  double: 2.71828
  array:
    - { booleanTrue: true, booleanFalse: false, string: hello, "null": ~, int: 1337, float: 3.14159, double: 2.71828 }
  object: { booleanTrue: true, booleanFalse: false, string: hello, "null": ~, int: 1337, float: 3.14159, double: 2.71828 }
  """
    .trimIndent()

val YamlMapExtensionsSuite by testSuite {
  val parsed: YamlMap = Yaml.decodeYamlMapFromString(sampleYaml)

  test("root pointer returns the receiver") {
    (parsed.elementAt(KPointer.ROOT) as YamlMap) shouldBeSameInstanceAs parsed
  }

  test("first-level primitives are addressable") {
    (parsed.elementAt(KPointer.from("/booleanTrue")) as YamlLiteral).content shouldBe "true"
    (parsed.elementAt(KPointer.from("/booleanFalse")) as YamlLiteral).content shouldBe "false"
    (parsed.elementAt(KPointer.from("/string")) as YamlLiteral).content shouldBe "hello"
    parsed.elementAt(KPointer.from("/null")) shouldBe YamlNull
    (parsed.elementAt(KPointer.from("/int")) as YamlLiteral).content shouldBe "1337"
    parsed.mapAt("/object") shouldNotBe null
    parsed.listAt("/array") shouldNotBe null
  }

  test("navigating into a primitive throws") {
    shouldThrow<IllegalStateException> { parsed.elementAt(KPointer.from("/string/x")) }
    shouldThrow<IllegalStateException> { parsed.elementAt(KPointer.from("/int/0")) }
  }

  test("nested map members are addressable") {
    val nested = parsed.mapAt("/object").shouldNotBeNull()

    (nested[YamlLiteral("string")] as YamlLiteral).content shouldBe "hello"
    (nested[YamlLiteral("int")] as YamlLiteral).content shouldBe "1337"
    nested[YamlLiteral("null")] shouldBe YamlNull
  }

  test("nested list-of-map members are addressable via pointer") {
    (parsed.elementAt(KPointer.from("/array/0/string")) as YamlLiteral).content shouldBe "hello"
    parsed.elementAt(KPointer.from("/array/0/null")) shouldBe YamlNull
  }

  test("absent key returns null") {
    parsed.elementAt("/missing") shouldBe null
    parsed.mapAt("/missing") shouldBe null
    parsed.listAt("/missing") shouldBe null
    parsed.primitiveAt("/missing") shouldBe null
  }
}
