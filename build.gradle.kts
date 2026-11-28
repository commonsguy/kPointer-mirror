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

import dev.detekt.gradle.Detekt
import dev.detekt.gradle.extensions.FailOnSeverity
import nl.littlerobots.vcu.plugin.resolver.VersionSelectors
import org.jetbrains.kotlin.gradle.targets.js.ir.KotlinJsIrLink
import org.jetbrains.kotlin.gradle.tasks.AbstractKotlinCompileTool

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

// Guard against subprojects that have no build file: applying the three plugins to a source-less
// project produces a phantom check task that exists only to be configured.
configure(subprojects.filter { it.buildFile.exists() }) {
  apply(plugin = "com.ncorti.ktfmt.gradle")
  apply(plugin = "com.squareup.sort-dependencies")
  apply(plugin = "dev.detekt")

  configure<com.ncorti.ktfmt.gradle.KtfmtExtension> {
    googleStyle()
    maxWidth.set(120)
  }

  configure<com.squareup.sort.SortDependenciesExtension> {
    insertBlankLines.set(true)
    check(true)
  }

  tasks.matching { it.name == "check" }.configureEach { dependsOn(rootProject.tasks.named("detektAll")) }
}

// ktfmt-gradle 0.27.0 builds each project's `*Scripts` task source by walking the entire project directory (every
// `build/` directory included) and filtering to top-level `.kts` files afterward. That walk races with tasks rewriting
// `build/` outputs and fails with "Could not read path". Restrict the walk to top-level scripts, as 0.28.0 does; remove
// this once ktfmt-gradle is upgraded.
allprojects {
  tasks
    .withType<com.ncorti.ktfmt.gradle.tasks.KtfmtBaseTask>()
    .matching { it.name.endsWith("Scripts") }
    .configureEach { setSource(fileTree(projectDir) { include("*.kts") }) }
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
  config.setFrom("config/detekt/detekt.yml")
  buildUponDefaultConfig = true
  failOnSeverity = FailOnSeverity.Warning
  debug = true
}

val checkAbi by tasks.registering {
  description = "Verify the ABI of every submodule against its committed dump"
  subprojects.forEach { sub -> dependsOn(sub.tasks.matching { it.name == "checkKotlinAbi" }) }
}

val updateAbi by tasks.registering {
  description = "Rewrite the committed ABI dump for every submodule"
  subprojects.forEach { sub -> dependsOn(sub.tasks.matching { it.name == "updateKotlinAbi" }) }
}

val generateConformanceManifest by tasks.registering { dependsOn(":kpointer-conformance:generateConformanceManifest") }

val checkConformanceManifest by tasks.registering { dependsOn(":kpointer-conformance:checkConformanceManifest") }

// The conformance suite's schemas declare "$id" URLs under https://kpointer.commonsware.com/conformance/, so the
// tree is mirrored into the Zensical site at that exact path; Zensical serves non-Markdown files verbatim, which
// makes every "$id" resolve once the site is deployed. This directory is generated (git-ignored); it is rebuilt by
// copyConformanceToSite.
val conformanceSourceDir: java.io.File = rootProject.layout.projectDirectory.dir("conformance").asFile
val conformanceSiteDir: java.io.File = rootProject.layout.projectDirectory.dir("site/docs/conformance").asFile

val copyConformanceToSite by
  tasks.registering(Sync::class) {
    description = "Mirror conformance/ into the Zensical site so its schema \$id URLs resolve"
    group = "documentation"
    from(conformanceSourceDir)
    into(conformanceSiteDir)
    // dist/ holds the committed, versioned ZIPs (see packageConformance); it is not part of the
    // conformance/ source tree, so Sync must be told not to delete it as an "extraneous" file.
    preserve { include("dist/**") }
  }

val checkConformanceSite by tasks.registering {
  description = "Verify that the published conformance site tree matches the source conformance/ directory"
  group = "verification"
  dependsOn(copyConformanceToSite)

  // Captured as plain locals (not top-level script properties) so the doLast action below does not need to
  // serialize a reference back to this build script, which the configuration cache disallows.
  val sourceDir = conformanceSourceDir
  val siteDir = conformanceSiteDir

  doLast {
    val sourceFiles = sourceDir.walk().filter { it.isFile }.map { it.relativeTo(sourceDir).path }.toSet()
    // dist/ holds the committed, versioned ZIPs; it is not part of the conformance/ source tree
    // (see the matching "preserve" exclusion on copyConformanceToSite), so it is excluded here too.
    val siteFiles =
      siteDir
        .walk()
        .filter { it.isFile }
        .map { it.relativeTo(siteDir).path }
        .filterNot { it.startsWith("dist${java.io.File.separatorChar}") }
        .toSet()
    val missing = sourceFiles - siteFiles
    val unexpected = siteFiles - sourceFiles
    val mismatched =
      (sourceFiles intersect siteFiles).filter {
        !sourceDir.resolve(it).readBytes().contentEquals(siteDir.resolve(it).readBytes())
      }

    if (missing.isNotEmpty() || unexpected.isNotEmpty() || mismatched.isNotEmpty()) {
      throw GradleException(
        buildString {
          appendLine("site/docs/conformance/ does not match conformance/; run ./gradlew copyConformanceToSite.")
          if (missing.isNotEmpty()) appendLine("  missing: ${missing.sorted().joinToString()}")
          if (unexpected.isNotEmpty()) appendLine("  unexpected: ${unexpected.sorted().joinToString()}")
          if (mismatched.isNotEmpty()) appendLine("  mismatched content: ${mismatched.sorted().joinToString()}")
        }
      )
    }
  }
}

// Versioned, self-contained distribution artifact for the conformance suite: fixtures, schemas,
// manifest.json, and conformance/README.md bundled into a single ZIP, named after the suite version
// so a porter can pin to it. Committed under site/docs/conformance/dist/ (see .gitignore) so every
// released version survives future site deploys.
val conformanceDistDir = rootProject.layout.projectDirectory.dir("site/docs/conformance/dist").asFile

val packageConformance by
  tasks.registering(Zip::class) {
    description = "Package the conformance suite into a versioned, deterministic ZIP archive"
    group = "distribution"
    archiveFileName.set("kpointer-conformance-${libs.versions.conformanceSuite.get()}.zip")
    destinationDirectory.set(conformanceDistDir)
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
    from(conformanceSourceDir)

    // Every dist/ ZIP is an immutable, permanently-retained release artifact (see the comment above
    // conformanceDistDir) — re-running this task at an unbumped conformanceSuite would otherwise
    // silently overwrite a version that's already been released. Refuse unless explicitly forced.
    val forced = providers.gradleProperty("forceConformancePackage").isPresent

    doFirst {
      val existing = archiveFile.get().asFile

      if (existing.exists() && !forced) {
        throw GradleException(
          "${existing.name} already exists at ${existing.parentFile} and dist/ ZIPs are never overwritten. Bump " +
            "conformanceSuite in gradle/libs.versions.toml first, or pass -PforceConformancePackage to override " +
            "intentionally."
        )
      }
    }
  }

val checksumConformancePackage by tasks.registering {
  description = "Emit a .sha256 sidecar for the packaged conformance ZIP"
  group = "distribution"
  dependsOn(packageConformance)

  val zipFileProvider = packageConformance.flatMap { it.archiveFile }

  doLast {
    val zipFile = zipFileProvider.get().asFile
    val digest = java.security.MessageDigest.getInstance("SHA-256")
    val hash = digest.digest(zipFile.readBytes()).joinToString("") { "%02x".format(it) }
    zipFile.resolveSibling("${zipFile.name}.sha256").writeText("$hash  ${zipFile.name}\n")
  }
}

val detektAll by
  tasks.registering(Detekt::class) {
    description = "Run detekt analysis on entire project"
    parallel = true
    buildUponDefaultConfig = true
    config.setFrom("config/detekt/detekt.yml")
    setSource(files(projectDir))
    include("**/*.kt", "**/*.kts")
    exclude("resources/", "**/build/**", "**/androidDebug/**", "**/build.gradle.kts", "**/docs/**")
  }

// hostTest only compiles a source set that some module's test task depends on, so a target with main
// code and no tests goes uncompiled by hostCheck. AbstractKotlinCompileTool is the common ancestor of
// KotlinCompile, Kotlin2JsCompile, and KotlinNativeCompile, so matching on it reaches every
// compilation across every target. KotlinJsIrLink is excluded: it only re-links already-typechecked
// klibs and surfaces no new errors, and its "Production" variant collides with
// jsNodeTest/wasmJsNodeTest's implicit dependency on the "Development" variant's output directory.
val compileAllKotlin by tasks.registering {
  description = "Compiles every Kotlin compilation across all submodules, tested or not"
  allprojects.forEach { proj ->
    dependsOn(proj.tasks.withType(AbstractKotlinCompileTool::class.java).matching { it !is KotlinJsIrLink })
  }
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

  subprojects.forEach { sub -> dependsOn(sub.tasks.matching { it.name in targetNames }) }
}

sortDependencies {
  insertBlankLines = true
  check(true)
}

// Fan out across allprojects via lazy per-project matching views (Gradle re-queries once each
// project's task container is populated, avoiding the eager-snapshot trap of reading task names too
// early). ktfmt and sort-dependencies are applied to the root project and every subproject, so each
// project has its own repair/check tasks; a bare-name dependsOn from a root task would wire only the
// root's copy. The umbrella ktfmtFormat/ktfmtCheck tasks do not propagate ordering to their
// per-source-set and *Scripts leaves, so match those leaves by name prefix.
fun aggregateAcrossAllProjects(predicate: (String) -> Boolean) = allprojects.map { proj ->
  proj.tasks.matching { predicate(it.name) }
}

val sortRepairTasks = aggregateAcrossAllProjects { it == "sortDependencies" }
val ktfmtRepairTasks = aggregateAcrossAllProjects { it.startsWith("ktfmtFormat") }
val formatTasks = sortRepairTasks + ktfmtRepairTasks

val sortCheckTasks = aggregateAcrossAllProjects { it == "checkSortDependencies" }
val ktfmtCheckTasks = aggregateAcrossAllProjects { it.startsWith("ktfmtCheck") }
val formatCheckTasks = sortCheckTasks + ktfmtCheckTasks

// sortDependencies and ktfmt both rewrite build scripts; run ktfmt last so it normalizes whatever
// raw indentation the dependency sort leaves behind.
ktfmtRepairTasks.forEach { repairs -> repairs.configureEach { mustRunAfter(sortRepairTasks) } }

// Every format check must observe the fully repaired sources; without this, checkSortDependencies /
// ktfmtCheck could run before their repair tasks in the `cleanup` graph and pass on stale content.
formatCheckTasks.forEach { checks -> checks.configureEach { mustRunAfter(formatTasks) } }

// The single source of truth for what verification the project runs. `check` consumes it directly;
// `hostCheck` consumes it plus the two host-only additions. Keeping one list is what stops a gate
// added to one entry point from being silently absent from the other. koverGateReport stays a bare
// string, root-only: kPointer applies com.commonsware.kovergate at the root, where koverGateReport is
// the aggregate that already runs every submodule's own gate task.
val projectCheckTasks = listOf(checkAbi, detektAll, "koverGateReport", checkConformanceManifest, checkConformanceSite)

tasks
  .matching { it.name == "check" }
  .configureEach {
    dependsOn(projectCheckTasks)
    dependsOn(formatCheckTasks)
  }

val hostCheck by tasks.registering {
  description =
    "Runs all non-browser verification: formatting, dependency sorting, detekt, ABI, coverage, and conformance"
  group = "verification"
  dependsOn(hostTest, compileAllKotlin)
  dependsOn(projectCheckTasks)
  dependsOn(formatCheckTasks)
}

tasks.register("cleanup") {
  description = "Perform mechanical reformatting, then check the project"
  dependsOn(formatTasks)
  dependsOn("hostCheck")
}

versionCatalogUpdate { versionSelector(VersionSelectors.PREFER_STABLE) }
