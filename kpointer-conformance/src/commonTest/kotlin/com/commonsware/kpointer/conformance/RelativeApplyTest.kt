/*
 Copyright 2026 Mark L. Murphy
 Licensed under the Apache License, Version 2.0.
*/

package com.commonsware.kpointer.conformance

import de.infix.testBalloon.framework.core.testSuite

internal fun loadRelativeApplyFixtures(): List<RelativeApplyFixture> =
  ConformanceFixtures.syntax["relative-apply"]?.let {
    RelativeApplyConformanceRunner.parseFixtures(it)
  } ?: error("syntax/relative-apply conformance fixtures not found")

val RelativeApplyConformanceSuite by testSuite {
  loadRelativeApplyFixtures().forEach { fx ->
    test("syntax/relative-apply: ${fx.name}") {
      when (val result = RelativeApplyConformanceRunner.runFixture(fx)) {
        is ConformanceResult.Passed -> Unit
        is ConformanceResult.Failed ->
          throw AssertionError(
            "Fixture '${result.name}' failed: expected=${result.expected} actual=${result.actual}"
          )
      }
    }
  }
}
