pluginManagement {
  repositories {
    google()
    mavenCentral()
    gradlePluginPortal()
  }
}

dependencyResolutionManagement {
  repositories {
    google()
    mavenCentral()
  }
}

gradle.allprojects { extra["konan.data.dir"] = settingsDir.resolve(".konan").absolutePath }

rootProject.name = "kPointer"

include(
  ":cli",
  ":kpointer-adapter",
  ":kpointer-conformance",
  ":kpointer-core",
  ":kpointer-ksoup",
  ":kpointer-kxs",
  ":kpointer-yamlkt",
)
