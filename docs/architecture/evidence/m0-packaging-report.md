# RIMS M0 Packaging Report

- Artifact: `rims-0.1.0-m0.jar`
- SHA-256: `e5cf6a3f7fc3905fe961f95b89d666a01b25d09785278754d1d4e1343df9800f`
- Size: 6392 bytes
- Result: **PASS**

| Check | Result | Detail |
|---|---|---|
| single-jar-in-libs | PASS | build/libs JARs: ['rims-0.1.0-m0.jar'] |
| zip-integrity | PASS | all entries pass CRC check |
| exactly-one-fabric-mod-json | PASS | entries: ['fabric.mod.json'] |
| class:io/github/shir0tak1na/rims/api/RimsApiModule.class | PASS | present |
| class:io/github/shir0tak1na/rims/api/RimsIdentity.class | PASS | present |
| class:io/github/shir0tak1na/rims/core/RimsCore.class | PASS | present |
| class:io/github/shir0tak1na/rims/data/RimsDataModule.class | PASS | present |
| class:io/github/shir0tak1na/rims/persistence/RimsPersistenceModule.class | PASS | present |
| class:io/github/shir0tak1na/rims/services/RimsServicesModule.class | PASS | present |
| bundled-first-party-classes | PASS | 8 file entries inspected |
| no-foreign-or-legacy-runtime-files | PASS | unexpected entries: [] |
| no-nested-jars | PASS | nested jars: [] |
| no-template-or-datapack-runtime | PASS | unexpected legacy entries: [] |
| manifest:Fabric-Minecraft-Version | PASS | expected '26.4.1', got '26.4.1' |
| manifest:Fabric-Loader-Version | PASS | expected '0.20.1', got '0.20.1' |
| manifest:Fabric-Loom-Version | PASS | expected '1.20.2', got '1.20.2' |
| manifest:Fabric-Mapping-Namespace | PASS | expected 'official', got 'official' |

Packaged classes: 6
