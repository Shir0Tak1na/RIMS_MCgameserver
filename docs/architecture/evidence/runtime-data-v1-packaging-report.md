# RIMS M0 Packaging Report

- Artifact: `rims-0.1.0-m0.jar`
- SHA-256: `c555af6d5b75458275129ccca36b75084176672a92607f7f6ef19d46f758e54d`
- Size: 33176 bytes
- Result: **PASS**

| Check | Result | Detail |
|---|---|---|
| single-jar-in-libs | PASS | build/libs JARs: ['rims-0.1.0-m0.jar'] |
| zip-integrity | PASS | all entries pass CRC check |
| exactly-one-fabric-mod-json | PASS | entries: ['fabric.mod.json'] |
| class:io/github/shir0tak1na/rims/api/RimsApiModule.class | PASS | present |
| class:io/github/shir0tak1na/rims/api/RimsIdentity.class | PASS | present |
| class:io/github/shir0tak1na/rims/api/runtime/ConfigSnapshot.class | PASS | present |
| class:io/github/shir0tak1na/rims/api/runtime/ConfigValue$BoolValue.class | PASS | present |
| class:io/github/shir0tak1na/rims/api/runtime/ConfigValue$IntValue.class | PASS | present |
| class:io/github/shir0tak1na/rims/api/runtime/ConfigValue$StringValue.class | PASS | present |
| class:io/github/shir0tak1na/rims/api/runtime/ConfigValue.class | PASS | present |
| class:io/github/shir0tak1na/rims/api/runtime/DataValidationError.class | PASS | present |
| class:io/github/shir0tak1na/rims/api/runtime/DataValidationException.class | PASS | present |
| class:io/github/shir0tak1na/rims/api/runtime/DefinitionBundle.class | PASS | present |
| class:io/github/shir0tak1na/rims/api/runtime/DefinitionRegistry$PinnedDefinitions.class | PASS | present |
| class:io/github/shir0tak1na/rims/api/runtime/DefinitionRegistry$Publication.class | PASS | present |
| class:io/github/shir0tak1na/rims/api/runtime/DefinitionRegistry.class | PASS | present |
| class:io/github/shir0tak1na/rims/api/runtime/Hashes.class | PASS | present |
| class:io/github/shir0tak1na/rims/api/runtime/InstanceRandom.class | PASS | present |
| class:io/github/shir0tak1na/rims/api/runtime/LootCatalog.class | PASS | present |
| class:io/github/shir0tak1na/rims/api/runtime/LootEntry$ItemEntry.class | PASS | present |
| class:io/github/shir0tak1na/rims/api/runtime/LootEntry$PoolReference.class | PASS | present |
| class:io/github/shir0tak1na/rims/api/runtime/LootEntry.class | PASS | present |
| class:io/github/shir0tak1na/rims/api/runtime/LootPool.class | PASS | present |
| class:io/github/shir0tak1na/rims/api/runtime/RuntimeDataVersion.class | PASS | present |
| class:io/github/shir0tak1na/rims/api/runtime/TextChecks.class | PASS | present |
| class:io/github/shir0tak1na/rims/core/RimsCore.class | PASS | present |
| class:io/github/shir0tak1na/rims/data/RimsDataModule.class | PASS | present |
| class:io/github/shir0tak1na/rims/persistence/RimsPersistenceModule.class | PASS | present |
| class:io/github/shir0tak1na/rims/services/RimsServicesModule.class | PASS | present |
| bundled-first-party-classes | PASS | 28 file entries inspected |
| no-foreign-or-legacy-runtime-files | PASS | unexpected entries: [] |
| no-nested-jars | PASS | nested jars: [] |
| no-template-or-datapack-runtime | PASS | unexpected legacy entries: [] |
| manifest:Fabric-Minecraft-Version | PASS | expected '26.4.1', got '26.4.1' |
| manifest:Fabric-Loader-Version | PASS | expected '0.20.1', got '0.20.1' |
| manifest:Fabric-Loom-Version | PASS | expected '1.20.2', got '1.20.2' |
| manifest:Fabric-Mapping-Namespace | PASS | expected 'official', got 'official' |

Packaged classes: 26
