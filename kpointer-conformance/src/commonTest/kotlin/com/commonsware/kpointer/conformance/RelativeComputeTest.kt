/*
 Copyright 2026 Mark L. Murphy
 Licensed under the Apache License, Version 2.0.
*/

package com.commonsware.kpointer.conformance

import de.infix.testBalloon.framework.core.testSuite

internal fun loadRelativeComputeFixtures(): List<RelativeComputeFixture> =
  ConformanceFixtures.syntax["relative-compute"]?.let {
    RelativeComputeConformanceRunner.parseFixtures(it)
  } ?: error("syntax/relative-compute conformance fixtures not found")

val RelativeComputeConformanceSuite by testSuite {
  loadRelativeComputeFixtures().forEach { fx ->
    test("syntax/relative-compute: ${fx.name}") {
      when (val result = RelativeComputeConformanceRunner.runFixture(fx)) {
        is ConformanceResult.Passed -> Unit
        is ConformanceResult.Failed ->
          throw AssertionError(
            "Fixture '${result.name}' failed: expected=${result.expected} actual=${result.actual}"
          )
      }
    }
  }
}
