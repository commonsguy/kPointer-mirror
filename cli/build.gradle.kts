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

import org.gradle.jvm.tasks.Jar
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.kotlinMultiplatform)
  alias(libs.plugins.kover)
  alias(libs.plugins.koverGate)
  alias(libs.plugins.shadow)
  alias(libs.plugins.testBalloon)
}

group = "com.commonsware.kpointer"

version = libs.versions.kpointer.get()

// Embeds conformance/full-report.schema.json as a Kotlin string constant so jvmTest can validate the CLI's own
// --full-report output against its published schema without a filesystem-relative-path dependency at test time.
val generateFullReportSchemaFixture =
  tasks.register("generateFullReportSchemaFixture") {
    val schemaFile = rootProject.layout.projectDirectory.file("conformance/full-report.schema.json")
    val outputDir = layout.buildDirectory.dir("generated/conformance/kotlin")

    inputs.file(schemaFile)
    outputs.dir(outputDir)

    doLast {
      fun String.escapeKotlinString(): String =
        replace("\\", "\\\\")
          .replace("\"", "\\\"")
          .replace("\n", "\\n")
          .replace("\r", "\\r")
          .replace("\t", "\\t")
          .replace("$", "\${\'$\'}")

      val out = outputDir.get().asFile.resolve("com/commonsware/kpointer/cli/FullReportSchemaFixture.kt")

      out.parentFile.mkdirs()
      out.writeText(
        buildString {
          appendLine("package com.commonsware.kpointer.cli")
          appendLine()
          appendLine("internal object FullReportSchemaFixture {")
          appendLine("  internal val schema: String = \"${schemaFile.asFile.readText().escapeKotlinString()}\"")
          appendLine("}")
        }
      )
    }
  }

kotlin {
  jvm {
    compilations.all { compileTaskProvider.configure { compilerOptions { jvmTarget.set(JvmTarget.JVM_11) } } }

    binaries { executable {} }
  }

  sourceSets {
    jvmMain {
      dependencies {
        implementation(project(":kpointer-conformance"))
        implementation(project(":kpointer-ksoup"))
        implementation(project(":kpointer-kxs"))
        implementation(project(":kpointer-yamlkt"))
        implementation(libs.clikt)
        implementation(libs.kotlinx.serialization)
      }
    }

    jvmTest {
      kotlin.srcDir(layout.buildDirectory.dir("generated/conformance/kotlin"))

      dependencies {
        implementation(libs.json.schema.validator)
        implementation(libs.testBalloon.core)
        implementation(libs.testBalloon.kotest)
      }
    }
  }
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask<*>>().configureEach {
  if (name.contains("Test", ignoreCase = true)) dependsOn(generateFullReportSchemaFixture)
}

tasks.register("hostTest") { dependsOn("jvmTest") }

tasks.withType<Jar>().named("shadowJar") {
  group = "shadow"
  archiveBaseName.set("kpointer")
  archiveClassifier.set("all")
  archiveVersion.set("")
  manifest {
    attributes["Implementation-Version"] = libs.versions.kpointer.get()
    attributes["Main-Class"] = "com.commonsware.kpointer.cli.MainKt"
  }
}

kover { reports { filters { excludes { annotatedBy("kotlinx.serialization.Serializable") } } } }

koverGate {
  minLineCoverage = 100
  minBranchCoverage = 75
  minInstructionCoverage = 97
  minMethodCoverage = 100
  minClassCoverage = 100
}

tasks.named("check") { dependsOn("koverGateReport") }
