/*
 Copyright 2026 Mark L. Murphy
 Licensed under the Apache License, Version 2.0.
*/

package com.commonsware.kpointer.conformance

import de.infix.testBalloon.framework.core.testSuite

internal fun loadSyntaxParseFixtures(): List<SyntaxParseFixture> =
  ConformanceFixtures.syntax["parsing"]?.let { SyntaxParseConformanceRunner.parseFixtures(it) }
    ?: error("syntax/parsing conformance fixtures not found")

val SyntaxParseConformanceSuite by testSuite {
  loadSyntaxParseFixtures().forEach { fx ->
    test("syntax/parse: ${fx.name}") {
      when (val result = SyntaxParseConformanceRunner.runFixture(fx)) {
        is ConformanceResult.Passed -> Unit
        is ConformanceResult.Failed ->
          throw AssertionError(
            "Fixture '${result.name}' failed: expected=${result.expected} actual=${result.actual}"
          )
      }
    }
  }
}
