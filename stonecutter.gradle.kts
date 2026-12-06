plugins {
    base
    id("dev.kikugie.stonecutter")
}

tasks.named("build") {
    dependsOn(subprojects.map { "${it.path}:build" })
}

if (!providers.gradleProperty("target").isPresent) {
    val buildLegacyFabric by tasks.registering(GradleBuild::class) {
        group = "build"
        description = "Build Fabric 1.20.1 in a separate Gradle build scope."
        buildName = "legacy-fabric"
        tasks = listOf(":fabric-1.20.1:build")
        startParameter.projectProperties = gradle.startParameter.projectProperties + ("target" to "fabric-1.20.1")
        startParameter.projectCacheDir = layout.projectDirectory.dir(".gradle/legacy-fabric").asFile
    }
    tasks.named("build") { dependsOn(buildLegacyFabric) }
}

stonecutter active null
