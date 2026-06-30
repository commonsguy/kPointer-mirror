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
  alias(libs.plugins.kotlinMultiplatform)
  alias(libs.plugins.kover)
  alias(libs.plugins.koverGate)
  alias(libs.plugins.poko)
  alias(libs.plugins.testBalloon)
  alias(libs.plugins.vanniktech.mavenPublish)
}

group = "com.commonsware.kpointer"

version = libs.versions.kpointer.get()

kotlin {
  explicitApi = ExplicitApiMode.Strict

  @OptIn(org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation::class) abiValidation { enabled.set(true) }

  jvm()

  androidLibrary {
    namespace = "com.commonsware.kpointer.kxs"
    compileSdk = libs.versions.android.compileSdk.get().toInt()
    minSdk = libs.versions.android.minSdk.get().toInt()

    withJava() // enable java compilation support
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
      api(project(":kpointer-adapter"))
      api(libs.kotlinx.serialization)
    }

    commonTest.dependencies {
      implementation(libs.testBalloon.core)
      implementation(libs.testBalloon.kotest)
    }

    named("androidHostTest") {
      dependencies {
        implementation(libs.junit.junit4)
        implementation(libs.testBalloon.core)
      }
    }
  }
}

dependencies { dokkaPlugin(libs.dokka.versioning.plugin) }

dokka {
  moduleName.set("kpointer-kxs")

  dokkaSourceSets.configureEach {
    reportUndocumented.set(true)
    skipEmptyPackages.set(true)
    skipDeprecated.set(false)

    val ref = providers.gradleProperty("DOKKA_REF").orNull ?: "branch/main"
    val repoUrl = "https://codeberg.org/commonsguy/kPointer/src/$ref/kpointer-kxs/src/commonMain/kotlin"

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

  coordinates(group.toString(), "kpointer-kxs", version.toString())

  configure(KotlinMultiplatform(javadocJar = JavadocJar.Dokka("dokkaGeneratePublicationHtml")))

  pom {
    name = "kPointer for Kotlinx Serialization JSON"
    description =
      "Support for reading and mutating kotlinx.serialization JsonObject and JsonArray values using JSON Pointer paths"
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

koverGate {
  // LINE: 100% achieved (all 51 lines covered)
  // BRANCH: 97.1% (33/34) - The uncovered branch is the null path of the `?.` null-coalescing operator on
  // line 46, which cannot be reached because `asKpaList()[pointer]` never returns null per the KpaList API.
  // INSTRUCTION: 99.3% (432/435) - Three instructions in the unreachable null-path get compiled but never executed.
  minLineCoverage = 100
  minBranchCoverage = 97
  minInstructionCoverage = 99
  minMethodCoverage = 100
  minClassCoverage = 100
}

tasks.named("check") { dependsOn("koverGateReport") }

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
