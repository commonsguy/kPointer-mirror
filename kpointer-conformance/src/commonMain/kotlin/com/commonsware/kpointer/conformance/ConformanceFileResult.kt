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
 * The result of running all fixtures in a single conformance file.
 *
 * @property schema The `$id` URL of the JSON Schema that governs this fixture file.
 * @property version The suite version string from the fixture file envelope.
 * @property cases Per-fixture results, in fixture-file order.
 */
@Suppress("detekt:LibraryEntitiesShouldNotBePublic")
public class ConformanceFileResult(
  /** The `$id` URL of the JSON Schema that governs this fixture file. */
  public val schema: String,
  /** The suite version string from the fixture file envelope. */
  public val version: String,
  /** Per-fixture results, in fixture-file order. */
  public val cases: List<ConformanceResult>,
)
