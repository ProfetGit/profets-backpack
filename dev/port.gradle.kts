// What differs per Minecraft version and loader besides the Java code: which files are left out, which mixins the jar
// lists, and how older versions want their recipes, tags and models. Applied from every build script (also forge-<mc>/).
import groovy.json.JsonOutput
import groovy.json.JsonSlurper

val mcv = project.extra["mcVersion"] as String
val loader = project.extra["loader"] as String
val nums = mcv.split(".").map { it.toInt() }
fun atLeast(vararg v: Int): Boolean {
    for (i in v.indices) {
        val d = nums.getOrElse(i) { 0 } - v[i]
        if (d != 0) return d > 0
    }
    return true
}

val newest = atLeast(26, 4)
val left = mutableListOf<String>()
listOf("fabric", "neoforge", "forge").filter { it != loader }.forEach { left += "**/platform/$it/**" }
// Trinkets, JEI and the page's film scenes: 26.4 Fabric only
if (!newest || loader != "fabric") left += listOf("**/platform/fabric/JeiCompat.java", "**/platform/fabric/TrinketSlot.java",
    "**/selftest/JeiScene.java", "**/selftest/PageFilm.java")
// the lantern's light on the graphics card: 26.4 only, older versions use the server's light blocks
if (!newest) left += listOf("**/client/light/**", "**/mixin/light/**", "**/mixin/iris/**", "**/selftest/LanternScenes.java")

tasks.withType<JavaCompile>().configureEach { exclude(left) }

// mixins that only fit some versions: name -> does it fit here
val fits: (String) -> Boolean = { name ->
    when {
        name.startsWith("light.") -> newest
        else -> true
    }
}

tasks.named<ProcessResources>("processResources") {
    inputs.file(rootProject.file(if (rootProject.file("dev/port.gradle.kts").exists()) "dev/port.gradle.kts" else "../dev/port.gradle.kts"))
    if (loader != "fabric") exclude("fabric.mod.json", "data/trinkets/**")
    if (!newest) exclude("profets_backpack.iris.mixins.json", "assets/profets_backpack/shaders/**")
    doLast {
        fun edit(path: String, change: (MutableMap<String, Any?>) -> Unit) {
            val f = File(destinationDir, path)
            if (!f.exists()) return
            @Suppress("UNCHECKED_CAST")
            val json = JsonSlurper().parse(f) as MutableMap<String, Any?>
            change(json)
            f.writeText(JsonOutput.prettyPrint(JsonOutput.toJson(json)) + "\n")
        }
        edit("profets_backpack.mixins.json") { json ->
            for (side in listOf("mixins", "client")) {
                @Suppress("UNCHECKED_CAST")
                val all = (json[side] as List<String>).filter(fits).toMutableList()
                if (side == "client" && atLeast(1, 21, 4) && !newest) all += "SpecialModelRenderersAccessor"
                json[side] = all
            }
            if (!atLeast(1, 21)) json["compatibilityLevel"] = "JAVA_17"
        }
        if (!newest) edit("fabric.mod.json") { json ->
            @Suppress("UNCHECKED_CAST")
            (json["entrypoints"] as MutableMap<String, Any?>).remove("jei_mod_plugin")
            json["mixins"] = listOf("profets_backpack.mixins.json")
        }
    }
}
