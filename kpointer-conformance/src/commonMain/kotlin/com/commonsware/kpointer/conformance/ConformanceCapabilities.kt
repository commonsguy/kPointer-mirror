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
 * Declares which optional kPointer features a conformance runner supports.
 *
 * Capabilities are named boolean flags. A runner that does not implement a feature declares it `false`; the conformance
 * suite then skips any case that requires that capability, producing a [ConformanceResult.Skipped] instead of running
 * the fixture. The kPointer reference implementation supports all capabilities, so [ALL] is appropriate when running
 * the full suite.
 *
 * @property jsPath Whether the runner supports JavaScript access path parsing and output (`"foo.bar"`, `"foo[0]"`
 *   syntax). JavaScript access path is a kPointer extension not defined in any RFC; implementations may omit it.
 */
@Suppress("detekt:LibraryEntitiesShouldNotBePublic")
public class ConformanceCapabilities(public val jsPath: Boolean = true) {
  public companion object {
    /** A capabilities profile declaring support for all optional features. */
    public val ALL: ConformanceCapabilities = ConformanceCapabilities()
  }
}
