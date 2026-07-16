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

package com.commonsware.kpointer.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.parameters.options.versionOption

/**
 * Root command for the kPointer CLI. Delegates work to its registered subcommands ([ConformanceCommand],
 * [ResolveCommand], [ValidateReportCommand]).
 */
internal class KPointerCommand : CliktCommand(name = "kpointer") {
  init {
    versionOption(KPointerCommand::class.java.getPackage()?.implementationVersion ?: "dev")
    subcommands(ConformanceCommand(), ResolveCommand(), ValidateReportCommand())
  }

  override fun help(context: Context): String =
    "kPointer CLI. Use 'kpointer conformance' to run conformance fixtures, " +
      "'kpointer resolve' to resolve a pointer against a document, or " +
      "'kpointer validate-report' to validate a --full-report JSON file."

  override fun run() = Unit
}
