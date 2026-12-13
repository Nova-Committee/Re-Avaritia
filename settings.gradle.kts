pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/")
        maven("https://maven.neoforged.net/releases")
        gradlePluginPortal()
        mavenCentral()
    }
    plugins {
        id("net.neoforged.moddev.legacyforge") version "2.0.131"
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.9.5"
}

rootProject.name = "Re-Avaritia"

val targets = file("gradle/targets.tsv").readLines().map { it.split('\t') }.associateBy { it[0] }
val requested = providers.gradleProperty("target").orNull?.split(',')?.toSet()
require(requested == null || requested.all { it in targets }) {
    "Unknown target in $requested. Available: ${targets.keys.joinToString()}"
}
// Loom 1.10 scans sibling Loom projects during remapJar and cannot use Loom 1.18's extensions.
val selected = requested ?: (targets.keys - "fabric-1.20.1")
require(!("fabric-1.20.1" in selected && selected.size > 1)) {
    "Build fabric-1.20.1 in its own Gradle invocation; its Loom 1.10 cannot share a build with the modern Fabric targets."
}

stonecutter {
    kotlinController = true
    create(rootProject) {
        for (name in selected) {
            version(name, targets.getValue(name)[1]).buildscript("targets/$name/build.gradle")
        }
    }
}

for (name in selected) {
    project(":$name").apply {
        projectDir = file("targets/$name")
        buildFileName = "build.gradle"
    }
}

dependencyResolutionManagement {
    versionCatalogs {
        for (name in selected) {
            val catalog = targets.getValue(name)[3].takeUnless { it == "-" } ?: continue
            create(catalog) { from(files("targets/$name/gradle/libs.versions.toml")) }
        }
    }
}
