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

val RunnerFailureSuite by testSuite {

  // ─── SyntaxParseConformanceRunner ───────────────────────────────────────────

  test("syntaxParse: parse error when success expected") {
    val fixture =
      SyntaxParseFixture(
        name = "test",
        input = "no-leading-slash",
        encoding = SyntaxEncoding.RFC6901,
        expect =
          SyntaxParseExpect.Success(
            rfc6901 = "/no-leading-slash",
            fragment = "#/no-leading-slash",
            depth = 1,
            isRoot = false,
          ),
      )

    SyntaxParseConformanceRunner.runFixture(fixture).shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  test("syntaxParse: wrong rfc6901 in success") {
    val fixture =
      SyntaxParseFixture(
        name = "test",
        input = "/a",
        encoding = SyntaxEncoding.RFC6901,
        expect = SyntaxParseExpect.Success(rfc6901 = "/b", fragment = "#/a", depth = 1, isRoot = false),
      )

    SyntaxParseConformanceRunner.runFixture(fixture).shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  test("syntaxParse: wrong fragment in success") {
    val fixture =
      SyntaxParseFixture(
        name = "test",
        input = "/a",
        encoding = SyntaxEncoding.RFC6901,
        expect = SyntaxParseExpect.Success(rfc6901 = "/a", fragment = "#/b", depth = 1, isRoot = false),
      )

    SyntaxParseConformanceRunner.runFixture(fixture).shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  test("syntaxParse: wrong dotNotation in success") {
    val fixture =
      SyntaxParseFixture(
        name = "test",
        input = "/a",
        encoding = SyntaxEncoding.RFC6901,
        expect =
          SyntaxParseExpect.Success(rfc6901 = "/a", fragment = "#/a", dotNotation = "wrong", depth = 1, isRoot = false),
      )

    SyntaxParseConformanceRunner.runFixture(fixture).shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  test("syntaxParse: wrong depth in success") {
    val fixture =
      SyntaxParseFixture(
        name = "test",
        input = "/a",
        encoding = SyntaxEncoding.RFC6901,
        expect = SyntaxParseExpect.Success(rfc6901 = "/a", fragment = "#/a", depth = 99, isRoot = false),
      )

    SyntaxParseConformanceRunner.runFixture(fixture).shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  test("syntaxParse: wrong isRoot in success") {
    val fixture =
      SyntaxParseFixture(
        name = "test",
        input = "/a",
        encoding = SyntaxEncoding.RFC6901,
        expect = SyntaxParseExpect.Success(rfc6901 = "/a", fragment = "#/a", depth = 1, isRoot = true),
      )

    SyntaxParseConformanceRunner.runFixture(fixture).shouldBeInstanceOf<ConformanceResult.Failed>()
  }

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

  // ─── RelativeApplyConformanceRunner ─────────────────────────────────────────

  test("relativeApply: error when pointer expected") {
    val fixture =
      RelativeApplyFixture(
        name = "test",
        base = "/a",
        relative = "5",
        expect = RelativeApplyResult.Pointer("/somewhere"),
      )

    RelativeApplyConformanceRunner.runFixture(fixture).shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  test("relativeApply: pointer mismatch") {
    val fixture =
      RelativeApplyFixture(name = "test", base = "/a", relative = "0", expect = RelativeApplyResult.Pointer("/b"))

    RelativeApplyConformanceRunner.runFixture(fixture).shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  test("relativeApply: index mismatch") {
    val fixture =
      RelativeApplyFixture(name = "test", base = "/a/0", relative = "0#", expect = RelativeApplyResult.Index(1))

    RelativeApplyConformanceRunner.runFixture(fixture).shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  test("relativeApply: key mismatch") {
    val fixture =
      RelativeApplyFixture(name = "test", base = "/a", relative = "0#", expect = RelativeApplyResult.Key("b"))

    RelativeApplyConformanceRunner.runFixture(fixture).shouldBeInstanceOf<ConformanceResult.Failed>()
  }

  // ─── RelativeComputeConformanceRunner ───────────────────────────────────────

  test("relativeCompute: result mismatch") {
    val fixture = RelativeComputeFixture(name = "test", from = "/a/b", to = "/a", expectedRelative = "99")

    RelativeComputeConformanceRunner.runFixture(fixture).shouldBeInstanceOf<ConformanceResult.Failed>()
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

  // ─── checkErrorKind ─────────────────────────────────────────────────────────

  test("checkErrorKind: null actual with non-null expected") {
    val result = checkErrorKind("test", "some-kind", null)

    val failed = result.shouldBeInstanceOf<ConformanceResult.Failed>()
    failed.actual shouldBe "error kind '<none>'"
  }
}
