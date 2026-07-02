/*
 Copyright 2026 Mark L. Murphy
 Licensed under the Apache License, Version 2.0.
*/

package com.commonsware.kpointer.conformance

import de.infix.testBalloon.framework.core.testSuite

internal fun loadAlgorithmResolveFixtures(): List<AlgorithmResolveFixture> =
  ConformanceFixtures.algorithm["resolve"]?.let {
    AlgorithmResolveConformanceRunner.parseFixtures(it)
  } ?: error("algorithm/resolve conformance fixtures not found")

val AlgorithmResolveConformanceSuite by testSuite {
  loadAlgorithmResolveFixtures().forEach { fx ->
    test("algorithm/resolve: ${fx.name}") {
      when (val result = AlgorithmResolveConformanceRunner.runFixture(fx)) {
        is ConformanceResult.Passed -> Unit
        is ConformanceResult.Failed ->
          throw AssertionError(
            "Fixture '${result.name}' failed: expected=${result.expected} actual=${result.actual}"
          )
      }
    }
  }
}
