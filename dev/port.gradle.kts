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
// the page's film scenes: 26.4 Fabric only
if (!newest || loader != "fabric") left += "**/selftest/PageFilm.java"

// other mods: which of them exist for this version and loader
val trinkets = loader == "fabric" || loader == "neoforge" && atLeast(26, 1)
val curios = loader == "neoforge" || loader == "forge" && !atLeast(1, 21)
val jei = loader != "forge" || !atLeast(26, 1)
if (!trinkets) left += "**/platform/compat/TrinketSlot.java"
if (!curios) left += "**/platform/compat/CurioSlot.java"
if (!jei) left += listOf("**/platform/compat/JeiCompat.java", "**/selftest/JeiScene.java")

// before 26: drawing and sleeping work differently, those files live in old/; no abandoned camps, no lost bags
val old = !atLeast(26, 1)
val modernMixins = listOf("ArmorStandRendererLayerMixin", "ArmorStandRendererMixin", "AvatarRendererLayerMixin", "AvatarRendererMixin", "CatRendererMixin",
    "DispatcherInvoker", "EntityRenderStateMixin", "LivingEntityMixin", "MoveArmorPoseMixin", "MoveHandsMixin", "MovePoseMixin", "ParrotOnShoulderLayerMixin", "PlayerModelMixin", "RecipeMapMixin", "StructureStartMixin", "TestCameraMixin", "TransmuteRecipeMixin")
val oldMixins = mapOf("mixins" to listOf("BedBlockMixin", "LivingEntitySleepMixin", "PlayerMixin", "RecipeManagerMixin", "ServerPlayerSleepMixin"),
    "client" to listOf("ArmorStandRendererMixin", "BlockEntityWithoutLevelRendererMixin", "CatRendererMixin", "ItemRendererMixin", "ParrotOnShoulderLayerMixin",
        "PlayerModelMixin", "PlayerRendererMixin"))
if (old) left += listOf("BagBlockRenderer", "BagItemRenderer", "BagLayer", "StandBagLayer", "DrawnState").map { "**/client/$it.java" } +
    modernMixins.map { "**/profetsbackpack/mixin/$it.java" } +
    listOf("**/bag/LostBags.java", "**/bag/BagMovePayload.java", "**/client/CarriedDraw.java", "**/client/StrapDraw.java", "**/client/moves/**")
else left += listOf("**/profetsbackpack/old/**", "**/mixin/old/**")
// the lantern's light on the graphics card: plain OpenGL before 26
val glMixins = listOf("BrightnessCombinerMixin", "GlStateManagerMixin", "LevelRendererMixin")
val oldLight = listOf("light.ClientLevelMixin", "light.EntityRendererMixin", "light.ParticleMixin")
val sodiumMixins = listOf("SodiumCopyMixin", "SodiumProgramMixin", "SodiumSourceMixin")
if (old) left += listOf("LevelExtractorMixin", "LevelRendererMixin", "LightCoordsUtilMixin", "PipelineBuilderMixin", "RenderPipelineBuilderMixin", "RenderSystemMixin").map { "**/profetsbackpack/mixin/light/$it.java" } +
    listOf("**/client/light/LightBuffers.java", "**/client/light/ShaderPatcher.java", "**/selftest/LanternScenes.java")
else left += listOf("**/client/light/OldLight.java") + sodiumMixins.map { "**/mixin/iris/$it.java" }
val oldest = !atLeast(1, 21)
val oldestMixins = mapOf("mixins" to listOf("FriendlyByteBufMixin", "SimpleContainerAccessor"), "client" to listOf("AbstractContainerScreenMixin"))
if (!oldest) left += oldestMixins.values.flatten().map { "**/mixin/old/$it.java" } + "**/profetsbackpack/old/net/**"
if (old) left += listOf("ExtraScenes", "FilmScenes", "GadgetScenes", "MoveScenes", "PackScenes", "Scenarios", "SortScene").map { "**/selftest/$it.java" }
else left += listOf("**/selftest/OldScenarios.java", "**/selftest/DrawFail.java", "**/selftest/CreateScene.java")

if (!newest) left += "**/ShaderPatcherTest.java"
val support = atLeast(26, 3) && !newest
if (!support) left += "**/mixin/SupportBlocksMixin.java"

tasks.withType<JavaCompile>().configureEach { exclude(left) }

// mixins that only fit some versions: name -> does it fit here
val fits: (String) -> Boolean = { name ->
    when {
        name == "SupportBlocksMixin" -> support
        old && name.startsWith("light.") -> name in oldLight
        old -> name !in modernMixins
        else -> true
    }
}

tasks.named<ProcessResources>("processResources") {
    inputs.file(rootProject.file(if (rootProject.file("dev/port.gradle.kts").exists()) "dev/port.gradle.kts" else "../dev/port.gradle.kts"))
    if (loader != "fabric") exclude("fabric.mod.json")
    if (!trinkets) exclude("data/trinkets/**")
    if (!curios) exclude("data/curios/**", "data/profets_backpack/curios/**")
    if (old) exclude("assets/profets_backpack/items/**", "data/profets_backpack/loot_table/**", "data/minecraft/tags/block/cats_can_lie_on.json")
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
                if (old) all += oldMixins.getValue(side).map { "old.$it" }
                if (old && side == "client") all += glMixins.map { "old.light.$it" }
                if (oldest) all += oldestMixins.getValue(side).map { "old.$it" }
                json[side] = all
            }
            if (!atLeast(1, 21)) json["compatibilityLevel"] = "JAVA_17"
        }
        edit("profets_backpack.iris.mixins.json") { json ->
            @Suppress("UNCHECKED_CAST")
            if (old) json["client"] = (json["client"] as List<String>) + sodiumMixins
            if (!atLeast(1, 21)) json["compatibilityLevel"] = "JAVA_17"
        }
        if (old) olden(destinationDir)
    }
}

fun write(f: File, json: Any?) {
    f.parentFile.mkdirs()
    f.writeText(JsonOutput.prettyPrint(JsonOutput.toJson(json)) + "\n")
}

/** Item models, sprites, recipes, tags and advancements the way 1.21.1 and 1.20.1 write them. */
@Suppress("UNCHECKED_CAST")
fun olden(out: File) {
    fun read(f: File) = JsonSlurper().parse(f) as MutableMap<String, Any?>
    val assets = File(out, "assets/profets_backpack")
    val data = File(out, "data/profets_backpack")
    val colors = listOf("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black")
    val tiers = listOf("leather", "iron", "netherite").map { "${it}_backpack" }

    // a bag in the hand is drawn by our own code; its flat icons hang off it, one per colour
    val display = (read(File(assets, "models/item/backpack_held.json"))["display"] as Map<String, Any?>) - "on_shelf"
    for (tier in tiers) {
        val icon = File(assets, "models/item/$tier.json")
        if (icon.readText().contains("builtin/entity")) continue
        icon.copyTo(File(assets, "models/item/${tier}_flat.json"), true)
        write(icon, mapOf("parent" to "minecraft:builtin/entity", "gui_light" to "front", "textures" to mapOf("particle" to "minecraft:block/brown_wool"),
            "display" to display,
            "overrides" to (listOf("flat") + colors).mapIndexed { i, name -> mapOf("predicate" to mapOf("custom_model_data" to i + 1), "model" to "profets_backpack:item/${tier}_$name") }))
    }

    // items and slot pictures live on the blocks' sheet
    val atlases = File(out, "assets/minecraft/atlases")
    val items = File(atlases, "items.json")
    if (items.exists()) {
        val atlas = read(items)
        val sources = (atlas["sources"] as List<MutableMap<String, Any?>>).toMutableList()
        for (s in sources) {
            fun moved(id: Any?) = (id as String).replace("profets_backpack:", "profets_backpack:palettes/")
            s["palette_key"] = moved(s["palette_key"])
            s["permutations"] = (s["permutations"] as Map<String, Any?>).mapValues { moved(it.value) }
        }
        for (png in File(assets, "textures/gui/sprites/container/slot").listFiles()!!.filter { it.name.endsWith(".png") }.sorted()) {
            val name = png.name.removeSuffix(".png")
            sources += mutableMapOf<String, Any?>("type" to "minecraft:single", "resource" to "profets_backpack:gui/sprites/container/slot/$name", "sprite" to "profets_backpack:container/slot/$name")
        }
        write(File(atlases, "blocks.json"), mapOf("sources" to sources))
        items.delete()
    }

    val components = atLeast(1, 21)
    fun ingredient(v: Any?): Any? = if (v !is String) v else if (v.startsWith("#")) mapOf("tag" to v.drop(1)) else mapOf("item" to v)
    fun result(id: String) = if (components) mapOf("id" to id) else mapOf("item" to id)
    for (f in File(data, "recipe").listFiles().orEmpty()) {
        val r = read(f)
        (r["key"] as Map<String, Any?>?)?.let { r["key"] = it.mapValues { e -> ingredient(e.value) } }
        (r["ingredients"] as List<Any?>?)?.let { r["ingredients"] = it.map(::ingredient) }
        for (part in listOf("template", "base", "addition")) if (r.containsKey(part)) r[part] = ingredient(r[part])
        if (r["type"] == "minecraft:crafting_transmute") {
            val count = (r["material_count"] as Int?) ?: 1
            val made = r["result"] as Map<String, Any?>
            val color = (made["components"] as Map<String, Any?>?)?.get("profets_backpack:color")
            r["type"] = "profets_backpack:refit"
            r["ingredients"] = listOf(ingredient(r["input"])) + List(count) { ingredient(r["material"]) }
            r["result"] = if (color == null) result(made["id"] as String)
                else if (components) mapOf("id" to "profets_backpack:leather_backpack", "components" to made["components"])
                else mapOf("item" to "profets_backpack:leather_backpack").also { r["color"] = color }
            r.keys.removeAll(listOf("input", "material", "material_count"))
        } else if (!components) {
            val made = r["result"] as Map<String, Any?>
            r["result"] = mapOf("item" to made["id"]) + (made["count"]?.let { mapOf("count" to it) } ?: mapOf())
        }
        write(f, r)
    }
    for (f in File(data, "advancement/recipes").listFiles().orEmpty()) {
        val a = read(f)
        for (c in (a["criteria"] as Map<String, MutableMap<String, Any?>>).values) {
            val how = c["conditions"] as MutableMap<String, Any?>
            how.remove("recipes")?.let { how["recipe"] = it }
            if (!components) (how["items"] as List<MutableMap<String, Any?>>?)?.forEach { i ->
                val id = i["items"] as? String ?: return@forEach
                if (id.startsWith("#")) { i.remove("items"); i["tag"] = id.drop(1) } else i["items"] = listOf(id)
            }
        }
        write(f, a)
    }
    val strap = File(data, "tags/item/strap_tools.json")
    if (strap.exists()) write(strap, mapOf("values" to (read(strap)["values"] as List<String>).filter { it != "#minecraft:spears" && (components || it != "minecraft:mace") }))
    if (!components) {
        for ((from, to) in listOf("recipe" to "recipes", "advancement" to "advancements", "tags/item" to "tags/items")) {
            val dir = File(data, from)
            if (!dir.exists()) continue
            dir.copyRecursively(File(data, to), true)
            dir.deleteRecursively()
        }
        for (mod in listOf("trinkets", "curios")) {
            val dir = File(out, "data/$mod/tags/item")
            if (!dir.exists()) continue
            dir.copyRecursively(File(out, "data/$mod/tags/items"), true)
            dir.deleteRecursively()
        }
    }
}
