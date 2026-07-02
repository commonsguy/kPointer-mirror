/*
 Copyright 2026 Mark L. Murphy
 Licensed under the Apache License, Version 2.0.
*/

package com.commonsware.kpointer.conformance

import de.infix.testBalloon.framework.core.testSuite

internal fun loadAlgorithmMutateFixtures(): List<AlgorithmMutateFixture> =
  ConformanceFixtures.algorithm["mutate"]?.let {
    AlgorithmMutateConformanceRunner.parseFixtures(it)
  } ?: error("algorithm/mutate conformance fixtures not found")

val AlgorithmMutateConformanceSuite by testSuite {
  loadAlgorithmMutateFixtures().forEach { fx ->
    test("algorithm/mutate: ${fx.name}") {
      when (val result = AlgorithmMutateConformanceRunner.runFixture(fx)) {
        is ConformanceResult.Passed -> Unit
        is ConformanceResult.Failed ->
          throw AssertionError(
            "Fixture '${result.name}' failed: expected=${result.expected} actual=${result.actual}"
          )
      }
    }
  }
}
