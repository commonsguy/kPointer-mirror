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

package com.commonsware.kpointer.conformance

import de.infix.testBalloon.framework.core.testSuite
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

val AlgorithmRunnerFailureSuite by testSuite {

  // ─── AlgorithmMutateConformanceRunner ───────────────────────────────────────

  test("algorithmMutate: list root fails with non-struct message") {
    val fixture =
      AlgorithmMutateFixture(
        name = "test",
        document = SimpleDocElement.ListElement(emptyList()),
        mutations = emptyList(),
        expect = AlgorithmMutateExpect.Error(),
      )

    val result = AlgorithmMutateConformanceRunner.runFixture(fixture)

    val failed = result.shouldBeInstanceOf<ConformanceResult.Failed>()
    failed.expected shouldBe "RebuildableKpaStruct document root"
  }

  test("algorithmMutate: mutation error when document expected") {
    val doc = SimpleDocElement.StructElement(mapOf("a" to SimpleDocElement.StringElement("x")))
    val fixture =
      AlgorithmMutateFixture(
        name = "test",
        document = doc,
        mutations = listOf(AlgorithmMutation.Remove("/missing")),
        expect = AlgorithmMutateExpect.Document(doc),
      )

    val result = AlgorithmMutateConformanceRunner.runFixture(fixture)

    val failed = result.shouldBeInstanceOf<ConformanceResult.Failed>()
    failed.expected shouldBe "success"
  }

  test("algorithmMutate: document mismatch") {
    val fixture =
      AlgorithmMutateFixture(
        name = "test",
        document = SimpleDocElement.StructElement(mapOf("a" to SimpleDocElement.StringElement("x"))),
        mutations = listOf(AlgorithmMutation.Set("/a", SimpleDocElement.StringElement("bar"))),
        expect =
          AlgorithmMutateExpect.Document(
            SimpleDocElement.StructElement(mapOf("a" to SimpleDocElement.StringElement("baz")))
          ),
      )

    AlgorithmMutateConformanceRunner.runFixture(fixture).shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  test("algorithmMutate: success when error expected") {
    val doc = SimpleDocElement.StructElement(mapOf("a" to SimpleDocElement.StringElement("x")))
    val fixture =
      AlgorithmMutateFixture(
        name = "test",
        document = doc,
        mutations = emptyList(),
        expect = AlgorithmMutateExpect.Error(errorCode = "KP-4002"),
      )

    AlgorithmMutateConformanceRunner.runFixture(fixture).shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  test("algorithmMutate: error when error expected passes") {
    val fixture =
      AlgorithmMutateFixture(
        name = "test",
        document = SimpleDocElement.StructElement(mapOf("a" to SimpleDocElement.StringElement("x"))),
        mutations = listOf(AlgorithmMutation.Remove("/missing")),
        expect = AlgorithmMutateExpect.Error(errorCode = "KP-4002"),
      )

    AlgorithmMutateConformanceRunner.runFixture(fixture).shouldBeInstanceOf<ConformanceResult.Passed>()
  }

  test("algorithmMutate: pointer parse error has no kpa error kind") {
    val fixture =
      AlgorithmMutateFixture(
        name = "test",
        document = SimpleDocElement.StructElement(mapOf("a" to SimpleDocElement.StringElement("x"))),
        mutations = listOf(AlgorithmMutation.Set("..foo", SimpleDocElement.StringElement("y"))),
        expect = AlgorithmMutateExpect.Error(errorCode = null),
      )

    AlgorithmMutateConformanceRunner.runFixture(fixture).shouldBeInstanceOf<ConformanceResult.Passed>()
  }

  // ─── AlgorithmResolveConformanceRunner ──────────────────────────────────────

  test("algorithmResolve: error when absent expected") {
    val fixture =
      AlgorithmResolveFixture(
        name = "test",
        document = SimpleDocElement.StructElement(mapOf("a" to SimpleDocElement.StringElement("x"))),
        pointer = "/a/nested",
        expect = AlgorithmResolveExpect.Absent,
      )

    AlgorithmResolveConformanceRunner.runFixture(fixture).shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  test("algorithmResolve: present when absent expected") {
    val fixture =
      AlgorithmResolveFixture(
        name = "test",
        document = SimpleDocElement.StructElement(mapOf("a" to SimpleDocElement.StringElement("x"))),
        pointer = "/a",
        expect = AlgorithmResolveExpect.Absent,
      )

    val result = AlgorithmResolveConformanceRunner.runFixture(fixture)

    val failed = result.shouldBeInstanceOf<ConformanceResult.Failed>()
    failed.expected shouldBe "null (absent)"
  }

  test("algorithmResolve: element mismatch") {
    val fixture =
      AlgorithmResolveFixture(
        name = "test",
        document = SimpleDocElement.StructElement(mapOf("a" to SimpleDocElement.StringElement("x"))),
        pointer = "/a",
        expect = AlgorithmResolveExpect.Element(SimpleDocElement.StringElement("y")),
      )

    AlgorithmResolveConformanceRunner.runFixture(fixture).shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  test("algorithmResolve: list root resolves element") {
    val fixture =
      AlgorithmResolveFixture(
        name = "test",
        document = SimpleDocElement.ListElement(listOf(SimpleDocElement.StringElement("x"))),
        pointer = "/0",
        expect = AlgorithmResolveExpect.Element(SimpleDocElement.StringElement("x")),
      )

    AlgorithmResolveConformanceRunner.runFixture(fixture).shouldBeInstanceOf<ConformanceResult.Passed>()
  }

  test("algorithmResolve: absent when element expected") {
    val fixture =
      AlgorithmResolveFixture(
        name = "test",
        document = SimpleDocElement.StructElement(mapOf("a" to SimpleDocElement.StringElement("x"))),
        pointer = "/missing",
        expect = AlgorithmResolveExpect.Element(SimpleDocElement.StringElement("x")),
      )

    val failed = AlgorithmResolveConformanceRunner.runFixture(fixture).shouldBeInstanceOf<ConformanceResult.Failed>()

    failed.actual shouldBe "null (absent)"
  }

  test("algorithmResolve: error when error expected passes") {
    val fixture =
      AlgorithmResolveFixture(
        name = "test",
        document = SimpleDocElement.StructElement(mapOf("a" to SimpleDocElement.StringElement("x"))),
        pointer = "/a/nested",
        expect = AlgorithmResolveExpect.Error(errorCode = "KP-3001"),
      )

    AlgorithmResolveConformanceRunner.runFixture(fixture).shouldBeInstanceOf<ConformanceResult.Passed>()
  }

  test("algorithmResolve: success when error expected") {
    val fixture =
      AlgorithmResolveFixture(
        name = "test",
        document = SimpleDocElement.StructElement(mapOf("a" to SimpleDocElement.StringElement("x"))),
        pointer = "/a",
        expect = AlgorithmResolveExpect.Error(errorCode = "KP-3001"),
      )

    AlgorithmResolveConformanceRunner.runFixture(fixture).shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  test("algorithmResolve: primitive root fails with non-container error") {
    val fixture =
      AlgorithmResolveFixture(
        name = "test",
        document = SimpleDocElement.StringElement("x"),
        pointer = "/a",
        expect = AlgorithmResolveExpect.Absent,
      )

    AlgorithmResolveConformanceRunner.runFixture(fixture).shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  test("algorithmResolve: primitive root with error expectation has no kpa error kind") {
    val fixture =
      AlgorithmResolveFixture(
        name = "test",
        document = SimpleDocElement.StringElement("x"),
        pointer = "/a",
        expect = AlgorithmResolveExpect.Error(errorCode = null),
      )

    AlgorithmResolveConformanceRunner.runFixture(fixture).shouldBeInstanceOf<ConformanceResult.Passed>()
  }

  // ─── SimpleDocElement ───────────────────────────────────────────────────────

  test("simpleDocElement: DoubleElement toKpaElement and matches") {
    val elem = SimpleDocElement.DoubleElement(3.14)
    val kpa = elem.toKpaElement()

    elem.matches(kpa) shouldBe true
    SimpleDocElement.DoubleElement(2.71).matches(kpa) shouldBe false
  }

  test("simpleDocElement: BooleanElement matches false") {
    val kpa = SimpleDocElement.BooleanElement(true).toKpaElement()

    SimpleDocElement.BooleanElement(false).matches(kpa) shouldBe false
  }

  test("simpleDocElement: LongElement matches false") {
    val kpa = SimpleDocElement.LongElement(1L).toKpaElement()

    SimpleDocElement.LongElement(2L).matches(kpa) shouldBe false
  }

  test("simpleDocElement: NullElement matches false for non-null primitive") {
    val kpa = SimpleDocElement.StringElement("x").toKpaElement()

    SimpleDocElement.NullElement.matches(kpa) shouldBe false
  }

  test("simpleDocElement: StructElement matches false for non-struct") {
    val kpa = SimpleDocElement.StringElement("x").toKpaElement()

    SimpleDocElement.StructElement(emptyMap()).matches(kpa) shouldBe false
  }

  test("simpleDocElement: ListElement matches false for non-list") {
    val kpa = SimpleDocElement.StringElement("x").toKpaElement()

    SimpleDocElement.ListElement(emptyList()).matches(kpa) shouldBe false
  }

  test("simpleDocElement: StringElement matches false for non-primitive") {
    val kpa = SimpleDocElement.StructElement(emptyMap()).toKpaElement()

    SimpleDocElement.StringElement("x").matches(kpa) shouldBe false
  }

  test("simpleDocElement: BooleanElement matches false for non-primitive") {
    val kpa = SimpleDocElement.StructElement(emptyMap()).toKpaElement()

    SimpleDocElement.BooleanElement(true).matches(kpa) shouldBe false
  }

  test("simpleDocElement: LongElement matches false for non-primitive") {
    val kpa = SimpleDocElement.StructElement(emptyMap()).toKpaElement()

    SimpleDocElement.LongElement(1L).matches(kpa) shouldBe false
  }

  test("simpleDocElement: DoubleElement matches false for non-primitive") {
    val kpa = SimpleDocElement.StructElement(emptyMap()).toKpaElement()

    SimpleDocElement.DoubleElement(1.0).matches(kpa) shouldBe false
  }

  test("simpleDocElement: NullElement matches false for non-primitive") {
    val kpa = SimpleDocElement.StructElement(emptyMap()).toKpaElement()

    SimpleDocElement.NullElement.matches(kpa) shouldBe false
  }

  test("simpleDocElement: LongElement matches true") {
    val kpa = SimpleDocElement.LongElement(5L).toKpaElement()

    SimpleDocElement.LongElement(5L).matches(kpa) shouldBe true
  }

  test("simpleDocElement: LongElement matches false for non-long primitive") {
    val kpa = SimpleDocElement.StringElement("x").toKpaElement()

    SimpleDocElement.LongElement(1L).matches(kpa) shouldBe false
  }

  test("simpleDocElement: StructElement matches true with nested fields") {
    val doc =
      SimpleDocElement.StructElement(
        mapOf("a" to SimpleDocElement.StringElement("x"), "b" to SimpleDocElement.LongElement(1L))
      )
    val kpa = doc.toKpaElement()

    doc.matches(kpa) shouldBe true
  }

  test("simpleDocElement: StructElement matches false for differing key sets") {
    val kpa = SimpleDocElement.StructElement(mapOf("a" to SimpleDocElement.StringElement("x"))).toKpaElement()

    SimpleDocElement.StructElement(
        mapOf("a" to SimpleDocElement.StringElement("x"), "b" to SimpleDocElement.StringElement("y"))
      )
      .matches(kpa) shouldBe false
  }

  test("simpleDocElement: ListElement matches true") {
    val doc = SimpleDocElement.ListElement(listOf(SimpleDocElement.StringElement("x")))
    val kpa = doc.toKpaElement()

    doc.matches(kpa) shouldBe true
  }

  test("simpleDocElement: ListElement matches false for differing sizes") {
    val kpa = SimpleDocElement.ListElement(listOf(SimpleDocElement.StringElement("x"))).toKpaElement()

    SimpleDocElement.ListElement(listOf(SimpleDocElement.StringElement("x"), SimpleDocElement.StringElement("y")))
      .matches(kpa) shouldBe false
  }

  // ─── parseFixtures errors ────────────────────────────────────────────────────

  test("algorithmMutate: parseFixtures throws when cases array is missing") {
    val outcome = runCatching { AlgorithmMutateConformanceRunner.parseFixtures("""{"version":"0.1.0"}""") }

    outcome.isFailure shouldBe true
  }

  test("algorithmResolve: parseFixtures throws when cases array is missing") {
    val outcome = runCatching { AlgorithmResolveConformanceRunner.parseFixtures("""{"version":"0.1.0"}""") }

    outcome.isFailure shouldBe true
  }

  // ─── checkErrorCode ─────────────────────────────────────────────────────────

  test("checkErrorCode: null actual with non-null expected") {
    val result = checkErrorCode("test", "KP-1001", null)

    val failed = result.shouldBeInstanceOf<ConformanceResult.Failed>()
    failed.actual shouldBe "error code '<none>'"
  }
}
