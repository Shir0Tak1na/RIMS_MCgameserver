dependencies {
    compileOnly(project(":rims-core"))
    compileOnly(project(":rims-trace"))
    compileOnly(project(":rims-loot"))
}

val generatedLootDir = layout.buildDirectory.dir("generated-loot")

val packagePubbLootDatapack by tasks.registering(Zip::class) {
    val repoRoot = rootProject.projectDir.parentFile
    archiveFileName.set("rims_pubb_loot.zip")
    destinationDirectory.set(generatedLootDir.map { it.dir("datapacks") })
    from(File(repoRoot, "pack.mcmeta"))
    from(File(repoRoot, "data/pubb/loot_table")) {
        into("data/pubb/loot_table")
    }
    from(File(repoRoot, "data/pubb/item_modifier")) {
        into("data/pubb/item_modifier")
    }
}

tasks.named<ProcessResources>("processResources") {
    dependsOn(packagePubbLootDatapack)
    from(generatedLootDir)
}
