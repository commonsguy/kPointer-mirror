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

import io.gitlab.arturbosch.detekt.Detekt
import nl.littlerobots.vcu.plugin.resolver.VersionSelectors

plugins {
  alias(libs.plugins.android.kotlin.multiplatform.library) apply false
  alias(libs.plugins.kotlin.serialization) apply false
  alias(libs.plugins.kotlinMultiplatform) apply false
  alias(libs.plugins.detekt)
  alias(libs.plugins.detektifier)
  alias(libs.plugins.dokka)
  alias(libs.plugins.kover)
  alias(libs.plugins.koverGate)
  alias(libs.plugins.ktfmt)
  alias(libs.plugins.poko) apply false
  alias(libs.plugins.sort.dependencies)
  alias(libs.plugins.vanniktech.mavenPublish) apply false
  id("nl.littlerobots.version-catalog-update") version "1.1.0"
}

configure<com.ncorti.ktfmt.gradle.KtfmtExtension> {
  googleStyle()
  maxWidth.set(120)
}

subprojects {
  apply(plugin = "com.ncorti.ktfmt.gradle")
  apply(plugin = "com.squareup.sort-dependencies")
  apply(plugin = "io.gitlab.arturbosch.detekt")

  configure<com.ncorti.ktfmt.gradle.KtfmtExtension> {
    googleStyle()
    maxWidth.set(120)
  }

  configure<com.squareup.sort.SortDependenciesExtension> {
    insertBlankLines.set(true)
    check(true)
  }
}

dependencies {
  detektPlugins(libs.detekt.rules.libraries)
  dokka(project(":kpointer-adapter"))
  dokka(project(":kpointer-core"))
  dokka(project(":kpointer-ksoup"))
  dokka(project(":kpointer-kxs"))
  dokka(project(":kpointer-yamlkt"))
  dokkaPlugin(libs.dokka.versioning.plugin)
  kover(project(":kpointer-adapter"))
  kover(project(":kpointer-conformance"))
  kover(project(":kpointer-core"))
  kover(project(":kpointer-ksoup"))
  kover(project(":kpointer-kxs"))
  kover(project(":kpointer-yamlkt"))
}

// The Dokka publication is emitted into the Zensical site under site/docs/api, so `zensical build`
// copies it into the generated site at /api/ rather than the API docs *being* the whole site.
// This directory is generated (git-ignored); it is rebuilt by dokkaGeneratePublicationHtml.
val apiDocsDir = rootProject.layout.projectDirectory.dir("site/docs/api")
val docArchiveDir = rootProject.layout.projectDirectory.dir("documentation/archive/${libs.versions.kpointer.get()}")

dokka {
  pluginsConfiguration {
    versioning {
      version.set(libs.versions.kpointer.get())
      olderVersionsDir.set(rootProject.layout.projectDirectory.dir("documentation/archive/"))
    }
  }
}

tasks.named("dokkaGeneratePublicationHtml", org.jetbrains.dokka.gradle.tasks.DokkaGeneratePublicationTask::class) {
  outputDirectory.set(apiDocsDir)
}

val publishDokkaArchive by
  tasks.registering(Copy::class) {
    description = "Copy the freshly generated Dokka publication into the committed archive directory"
    dependsOn("dokkaGeneratePublicationHtml")
    from(apiDocsDir)
    into(docArchiveDir)
  }

kover {
  reports {
    total {
      xml
      html
    }
  }
}

detekt {
  toolVersion = "1.23.8"
  config.setFrom("config/detekt/detekt.yml")
  buildUponDefaultConfig = true
  debug = true
}

val checkAbi by tasks.registering {
  description = "Verify the ABI of every submodule against its committed dump"
  subprojects.forEach { dependsOn("${it.path}:checkKotlinAbi") }
}

val updateAbi by tasks.registering {
  description = "Rewrite the committed ABI dump for every submodule"
  subprojects.forEach { dependsOn("${it.path}:updateKotlinAbi") }
}

val generateConformanceManifest by tasks.registering { dependsOn(":kpointer-conformance:generateConformanceManifest") }

val checkConformanceManifest by tasks.registering { dependsOn(":kpointer-conformance:checkConformanceManifest") }

val detektAll by
  tasks.registering(Detekt::class) {
    description = "Run detekt analysis on entire project"
    parallel = true
    buildUponDefaultConfig = true
    config.setFrom("config/detekt/detekt.yml")
    setSource(files(projectDir))
    include("**/*.kt", "**/*.kts")
    exclude("resources/", "**/build/**", "**/androidDebug/**", "**/commonTest/**", "**/build.gradle.kts", "**/docs/**")
  }

val hostTest by tasks.registering {
  description = "Runs all non-browser tests across all submodules"
  val targetNames =
    listOf(
      "iosSimulatorArm64Test",
      "iosX64Test",
      "jsNodeTest",
      "jvmTest",
      "linuxX64Test",
      "testAndroidHostTest",
      "wasmJsNodeTest",
    )

  subprojects.forEach { sub ->
    targetNames.forEach { name ->
      if (name in sub.tasks.names) {
        dependsOn("${sub.path}:$name")
      }
    }
  }
}

sortDependencies {
  insertBlankLines = true
  check(true)
}

tasks.check {
  dependsOn("checkSortDependencies", "ktfmtCheck", "detekt", "koverGateReport", checkConformanceManifest)
  subprojects.forEach { dependsOn("${it.path}:check") }
}

val formatTasks = listOf("ktfmtFormat", "sortDependencies")

tasks.register("cleanup") {
  description = "Perform mechanical reformatting, then check the project"
  dependsOn(formatTasks + "check")
}

tasks.named("check") { mustRunAfter(formatTasks) }

versionCatalogUpdate { versionSelector(VersionSelectors.PREFER_STABLE) }
