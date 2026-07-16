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

@file:OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)

import com.android.build.api.dsl.androidLibrary
import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.KotlinMultiplatform
import org.jetbrains.kotlin.gradle.dsl.ExplicitApiMode
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.android.kotlin.multiplatform.library)
  alias(libs.plugins.dokka)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.kotlinMultiplatform)
  alias(libs.plugins.kover)
  alias(libs.plugins.koverGate)
  alias(libs.plugins.poko)
  alias(libs.plugins.testBalloon)
  alias(libs.plugins.vanniktech.mavenPublish)
}

group = "com.commonsware.kpointer"

version = libs.versions.kpointer.get()

val generateConformanceFixtures =
  tasks.register("generateConformanceFixtures") {
    val conformanceDir = rootProject.layout.projectDirectory.dir("conformance")
    val outputDir = layout.buildDirectory.dir("generated/conformance/kotlin")
    val suiteVersion = libs.versions.conformanceSuite.get()

    inputs.dir(conformanceDir)
    inputs.property("suiteVersion", suiteVersion)
    outputs.dir(outputDir)

    doLast {
      fun String.escapeKotlinString(): String =
        replace("\\", "\\\\")
          .replace("\"", "\\\"")
          .replace("\n", "\\n")
          .replace("\r", "\\r")
          .replace("\t", "\\t")
          .replace("$", "\${\'$\'}")

      fun buildFixtureEntries(dir: java.io.File): String {
        if (!dir.exists()) return ""

        return buildString {
          dir
            .walk()
            .filter { it.isFile && it.extension == "json" && !it.name.endsWith(".schema.json") }
            .sortedBy { it.name }
            .forEach { f ->
              appendLine("    \"${f.nameWithoutExtension}\" to \"${f.readText().escapeKotlinString()}\",")
            }
        }
      }

      fun buildSchemaEntries(conformanceRoot: java.io.File): String = buildString {
        listOf("syntax", "algorithm").forEach { dirName ->
          val dir = conformanceRoot.resolve(dirName)

          if (dir.exists()) {
            dir
              .walk()
              .filter { it.isFile && it.name.endsWith(".schema.json") }
              .sortedBy { it.name }
              .forEach { f ->
                val baseName = f.name.removeSuffix(".schema.json")
                appendLine("    \"$dirName/$baseName\" to \"${f.readText().escapeKotlinString()}\",")
              }
          }
        }
      }

      val out = outputDir.get().asFile.resolve("com/commonsware/kpointer/conformance/ConformanceFixtures.kt")

      out.parentFile.mkdirs()
      out.writeText(
        buildString {
          appendLine("package com.commonsware.kpointer.conformance")
          appendLine()
          appendLine("internal object ConformanceFixtures {")
          appendLine("  internal const val suiteVersion: String = \"${suiteVersion.escapeKotlinString()}\"")
          appendLine()
          appendLine("  internal val algorithm: Map<String, String> = mapOf(")
          append(buildFixtureEntries(conformanceDir.dir("algorithm").asFile))
          appendLine("  )")
          appendLine()
          appendLine("  internal val schemas: Map<String, String> = mapOf(")
          append(buildSchemaEntries(conformanceDir.asFile))
          appendLine("  )")
          appendLine()
          appendLine("  internal val syntax: Map<String, String> = mapOf(")
          append(buildFixtureEntries(conformanceDir.dir("syntax").asFile))
          appendLine("  )")
          appendLine()
          appendLine(
            "  internal val errorCodes: String = \"${conformanceDir.file("error-codes.json").asFile.readText().escapeKotlinString()}\""
          )
          appendLine()
          appendLine(
            "  internal val errorCodesSchema: String = \"${conformanceDir.file("error-codes.schema.json").asFile.readText().escapeKotlinString()}\""
          )
          appendLine("}")
        }
      )
    }
  }

kotlin {
  explicitApi = ExplicitApiMode.Strict

  @OptIn(org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation::class) abiValidation { enabled.set(true) }

  jvm { compilations.all { compileTaskProvider.configure { compilerOptions { jvmTarget.set(JvmTarget.JVM_11) } } } }

  androidLibrary {
    namespace = "com.commonsware.kpointer.conformance"
    compileSdk = libs.versions.android.compileSdk.get().toInt()
    minSdk = libs.versions.android.minSdk.get().toInt()

    withJava()
    withHostTestBuilder {}.configure {}
    withDeviceTestBuilder { sourceSetTreeName = "test" }

    compilations.all { compileTaskProvider.configure { compilerOptions.jvmTarget.set(JvmTarget.JVM_11) } }
  }

  iosX64()
  iosArm64()
  iosSimulatorArm64()
  linuxX64()

  js {
    browser()
    nodejs()
  }

  wasmJs {
    browser()
    nodejs()
  }

  sourceSets {
    commonMain.dependencies {
      implementation(project(":kpointer-adapter"))
      implementation(project(":kpointer-core"))
      implementation(libs.kotlinx.serialization)
    }

    commonTest {
      kotlin.srcDir(layout.buildDirectory.dir("generated/conformance/kotlin"))

      dependencies {
        implementation(libs.json.schema.validator)
        implementation(libs.testBalloon.core)
        implementation(libs.testBalloon.kotest)
      }
    }

    named("androidHostTest") {
      dependencies {
        implementation(libs.junit.junit4)
        implementation(libs.testBalloon.core)
      }
    }
  }
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask<*>>().configureEach {
  if (name.contains("Test", ignoreCase = true)) dependsOn(generateConformanceFixtures)
}

dependencies { dokkaPlugin(libs.dokka.versioning.plugin) }

dokka {
  moduleName.set("kpointer-conformance")

  dokkaSourceSets.configureEach {
    reportUndocumented.set(true)
    skipEmptyPackages.set(true)
    skipDeprecated.set(false)

    val ref = providers.gradleProperty("DOKKA_REF").orNull ?: "branch/main"
    val repoUrl = "https://codeberg.org/commonsguy/kPointer/src/$ref/kpointer-conformance/src/commonMain/kotlin"

    sourceLink {
      localDirectory.set(project.file("src/commonMain/kotlin"))
      remoteUrl(repoUrl)
      remoteLineSuffix.set("#L")
    }
  }
}

mavenPublishing {
  publishToMavenCentral()

  signAllPublications()

  coordinates(group.toString(), "kpointer-conformance", version.toString())

  configure(KotlinMultiplatform(javadocJar = JavadocJar.Dokka("dokkaGeneratePublicationHtml")))

  pom {
    name = "kPointer"
    description = "Conformance test suite runner for RFC 6901 JSON Pointer implementations"
    inceptionYear = "2026"
    url = "https://codeberg.org/commonsguy/kPointer"

    licenses {
      license {
        name.set("The Apache License, Version 2.0")
        url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
      }
    }

    developers {
      developer {
        id = "commonsguy"
        name = "Mark Murphy"
        url = "https://commonsware.com"
      }
    }

    scm {
      url = "https://codeberg.org/commonsguy/kPointer"
      connection = "scm:git:https://codeberg.org/commonsguy/kPointer.git"
      developerConnection = "scm:git:ssh://codeberg.org/commonsguy/kPointer.git"
    }
  }
}

kover { reports { filters { excludes { annotatedBy("kotlinx.serialization.Serializable") } } } }

koverGate {
  minLineCoverage = 96
  minBranchCoverage = 75
  minInstructionCoverage = 97
  minMethodCoverage = 100
  minClassCoverage = 100
}

tasks.named("check") { dependsOn("koverGateReport", "checkConformanceManifest") }

// The linuxX64 test binary links the native variant of json-schema-validator (via its
// karacteristics transitive dependency), which requires libunistring from the Linux sysroot.
// The macOS Kotlin/Native "essentials" LLVM distribution does not ship that library, so the
// cross-link fails on non-Linux hosts. This dependency is unique to this module's test source
// set, so no other module is affected. Skip the link and test on non-Linux hosts; CI on Linux
// still exercises them.
if (!org.gradle.internal.os.OperatingSystem.current().isLinux) {
  tasks.matching { it.name == "linkDebugTestLinuxX64" || it.name == "linuxX64Test" }.configureEach { enabled = false }
}

val hostTest by tasks.registering {
  description = "Runs all non-browser tests"
  listOf(
      "iosSimulatorArm64Test",
      "iosX64Test",
      "jsNodeTest",
      "jvmTest",
      "linuxX64Test",
      "testAndroidHostTest",
      "wasmJsNodeTest",
    )
    .forEach { name ->
      if (name in tasks.names) {
        dependsOn(name)
      }
    }
}

val conformanceManifestRootDir = rootProject.layout.projectDirectory.dir("conformance")
val conformanceManifestFile = conformanceManifestRootDir.file("manifest.json")
val conformanceManifestMainClass = "com.commonsware.kpointer.conformance.GenerateManifestMainKt"

val generateConformanceManifest =
  tasks.register<JavaExec>("generateConformanceManifest") {
    description = "Regenerate conformance/manifest.json from the fixture files"
    group = "verification"
    classpath(tasks.named("jvmJar"), configurations.named("jvmRuntimeClasspath"))
    mainClass.set(conformanceManifestMainClass)
    inputs.dir(conformanceManifestRootDir)
    outputs.file(conformanceManifestFile)
    args(
      conformanceManifestRootDir.asFile.path,
      libs.versions.conformanceSuite.get(),
      conformanceManifestFile.asFile.path,
    )
  }

val checkConformanceManifest =
  tasks.register<JavaExec>("checkConformanceManifest") {
    description = "Verify that conformance/manifest.json matches the fixture files"
    group = "verification"
    classpath(tasks.named("jvmJar"), configurations.named("jvmRuntimeClasspath"))
    mainClass.set(conformanceManifestMainClass)

    val generatedManifest = layout.buildDirectory.file("tmp/checkConformanceManifest/manifest.json")
    val committedManifestFile = conformanceManifestFile.asFile

    inputs.dir(conformanceManifestRootDir)
    outputs.file(generatedManifest)
    args(
      conformanceManifestRootDir.asFile.path,
      libs.versions.conformanceSuite.get(),
      generatedManifest.get().asFile.path,
    )

    doLast {
      if (!committedManifestFile.exists()) {
        throw GradleException(
          "conformance/manifest.json is missing; run ./gradlew generateConformanceManifest and commit the result."
        )
      }

      if (committedManifestFile.readText() != generatedManifest.get().asFile.readText()) {
        throw GradleException(
          "conformance/manifest.json is out of date; run ./gradlew generateConformanceManifest and commit the result."
        )
      }
    }
  }
