pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.fabricmc.net/") { name = "Fabric" }
        maven("https://maven.neoforged.net/releases/") { name = "NeoForged" }
        maven("https://maven.minecraftforge.net/") { name = "MinecraftForge" }
        maven("https://maven.kikugie.dev/releases") { name = "KikuGie" }
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.9.8"
}

stonecutter {
    create(rootProject) {
        fun target(mc: String, vararg loaders: String) =
            loaders.forEach { version("$mc-$it", mc).buildscript = "build.$it.gradle.kts" }

        fun legacy(mc: String, loader: String, file: String) = version("$mc-$loader", mc).apply { buildscript = file }

        // Forge 1.21.1 and 1.20.1 are small projects of their own: forge-1.21.1/, forge-1.20.1/
        legacy("1.20.1", "fabric", "build.fabric-legacy.gradle.kts")
        legacy("1.21.1", "fabric", "build.fabric-legacy.gradle.kts")
        legacy("1.21.1", "neoforge", "build.neoforge-legacy.gradle.kts")
        target("26.3", "fabric", "neoforge", "forge")
        target("26.4", "fabric", "neoforge", "forge")
        vcsVersion = "26.4-fabric"
    }
}

rootProject.name = "profets_backpack"
