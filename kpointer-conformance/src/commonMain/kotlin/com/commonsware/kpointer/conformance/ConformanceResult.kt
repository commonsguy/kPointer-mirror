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

/** The outcome of running a single conformance fixture. */
public sealed interface ConformanceResult {
  /** The name of the fixture that produced this result. */
  public val name: String

  /** The fixture passed: the actual output matched the expected outcome. */
  public data class Passed(override val name: String) : ConformanceResult

  /** The fixture failed: the actual output did not match the expected outcome. */
  public data class Failed(
    override val name: String,
    /** The expected value. */
    val expected: String,
    /** The actual value produced. */
    val actual: String,
  ) : ConformanceResult
}
