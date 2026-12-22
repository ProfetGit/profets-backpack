plugins {
    id("net.neoforged.moddev")
}

val mc = stonecutter.current.version
val modId = property("mod.id") as String
val mcNext = mc.split(".").let { "${it[0]}.${it[1].toInt() + 1}" }

version = "${property("mod.version")}+$mc-neoforge"
group = property("mod.group") as String
base.archivesName = modId

neoForge {
    version = property("deps.neoforge") as String

    runs {
        register("client") {
            client()
            gameDirectory = file("run/")
            programArguments.addAll("--username", "Builder")
        }
        register("server") {
            server()
            gameDirectory = file("run-server/")
        }
    }

    mods {
        register(modId) {
            sourceSet(sourceSets["main"])
        }
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 25
    options.encoding = "UTF-8"
}

repositories {
    mavenCentral()
    exclusiveContent {
        forRepository { maven("https://api.modrinth.com/maven") }
        filter { includeGroup("maven.modrinth") }
    }
}

dependencies {
    // optional, used only when installed: the back slot of Curios or Trinkets, Just Enough Items' plus button
    compileOnly("maven.modrinth:curios:${if (mc == "26.4") "kSx3HRFK" else "bSnCUKKF"}")
    compileOnly("maven.modrinth:trinkets-updated:${if (mc == "26.4") "vL6jFN3i" else "lVR1OKgV"}")
    compileOnly("maven.modrinth:jei:${if (mc == "26.4") "dxwMsmOi" else "h0ChCCm1"}")
    testImplementation(platform("org.junit:junit-bom:5.13.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    // moddev keeps Minecraft's libraries off the test classpath; 26.x ships gson 2.14.0
    testImplementation("com.google.code.gson:gson:2.14.0")
}

tasks.test {
    useJUnitPlatform()
}

sourceSets.main { resources.srcDir(rootProject.file("src/loader-resources/neoforge")) }

tasks.processResources {
    exclude("pack.mcmeta")
    exclude("fabric.mod.json", "META-INF/mods.toml")
    val props = mapOf(
        "version" to project.version.toString(),
        "mc" to mc,
        "mc_next" to mcNext,
        "name" to project.property("mod.name"),
        "description" to project.property("mod.description"),
        "author" to project.property("mod.author"),
        "homepage" to project.property("mod.homepage"),
    )
    inputs.properties(props)
    filesMatching("META-INF/neoforge.mods.toml") { expand(props) }
}

tasks.named<Jar>("jar") {
    from(rootProject.file("LICENSE"))
}

// moddev keeps Minecraft off the test classpath, and the unit tests use TagKey and DataResult: they run on the Fabric
// target of the same sources (:26.3-fabric:test)
tasks.named("compileTestJava") { enabled = false }
tasks.test { enabled = false }

extra["mcVersion"] = mc
extra["loader"] = "neoforge"
apply(from = rootProject.file("../../tools/Backport/renames.gradle.kts"))
apply(from = rootProject.file("dev/port.gradle.kts"))
