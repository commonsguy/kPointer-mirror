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

/**
 * Decides a fixture outcome for an operation that failed as expected, honoring the fixture's optional `errorCode`.
 *
 * When [expected] is `null` the fixture accepts any failure. Otherwise the [actual] code must equal [expected].
 */
internal fun checkErrorCode(name: String, expected: String?, actual: String?): ConformanceResult =
  if (expected == null || expected == actual) {
    ConformanceResult.Passed(name)
  } else {
    ConformanceResult.Failed(
      name = name,
      expected = "error code '$expected'",
      actual = "error code '${actual ?: "<none>"}'",
    )
  }
