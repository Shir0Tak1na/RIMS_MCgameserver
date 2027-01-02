#!/usr/bin/env python3
"""RFM-004 packaging gate for the single installable RIMS Mod JAR (stdlib only)."""
from __future__ import annotations

import argparse
import hashlib
import json
import re
import sys
import zipfile
from datetime import datetime, timezone
from pathlib import Path

EXPECTED_ID = 'rims'
EXPECTED_VERSION = '0.1.0-m0'
EXPECTED_ENTRYPOINT = 'io.github.shir0tak1na.rims.core.RimsCore'
EXPECTED_MC = '26.4.1'
EXPECTED_LOADER = '0.20.1'
EXPECTED_LOOM = '1.20.2'
REQUIRED_CLASSES = {
    EXPECTED_ENTRYPOINT.replace('.', '/') + '.class': 'rims-core',
    'io/github/shir0tak1na/rims/api/RimsIdentity.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/RimsApiModule.class': 'rims-api',
    'io/github/shir0tak1na/rims/services/RimsServicesModule.class': 'rims-services',
    'io/github/shir0tak1na/rims/persistence/RimsPersistenceModule.class': 'rims-persistence',
    'io/github/shir0tak1na/rims/data/RimsDataModule.class': 'rims-data',
    # Formal runtime-data contracts v1 (pure Java, bundled from rims-api).
    'io/github/shir0tak1na/rims/api/runtime/ConfigSnapshot.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/runtime/ConfigValue.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/runtime/ConfigValue$BoolValue.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/runtime/ConfigValue$IntValue.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/runtime/ConfigValue$StringValue.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/runtime/DataValidationError.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/runtime/DataValidationException.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/runtime/DefinitionBundle.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/runtime/DefinitionRegistry.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/runtime/DefinitionRegistry$PinnedDefinitions.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/runtime/DefinitionRegistry$Publication.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/runtime/Hashes.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/runtime/InstanceRandom.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/runtime/LootCatalog.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/runtime/LootEntry.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/runtime/LootEntry$ItemEntry.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/runtime/LootEntry$PoolReference.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/runtime/LootPool.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/runtime/RuntimeDataVersion.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/runtime/TextChecks.class': 'rims-api',
    # Formal item authoring contracts and production runtime (rims-api/data/services/core).
    'io/github/shir0tak1na/rims/api/item/InvalidReason.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/item/RimsItemData.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/item/RimsItemDefinition.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/item/RimsItemId.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/item/RimsItemIdentification.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/item/RimsItemIdentification$Invalid.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/item/RimsItemIdentification$NotRimsItem.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/item/RimsItemIdentification$Valid.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/item/RimsItemView.class': 'rims-api',
    'io/github/shir0tak1na/rims/core/RimsItemCommands.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsItemHost.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsItemReloadResult.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/StarterItemPack.class': 'rims-core',
    'io/github/shir0tak1na/rims/data/item/AuthoringProblem.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/item/ItemAuthoringParser.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/item/ItemAuthoringParser$JArray.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/item/ItemAuthoringParser$JBool.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/item/ItemAuthoringParser$JNull.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/item/ItemAuthoringParser$JNumber.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/item/ItemAuthoringParser$JObject.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/item/ItemAuthoringParser$JsonReader.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/item/ItemAuthoringParser$JsonValue.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/item/ItemAuthoringParser$JString.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/item/ItemAuthoringParser$ParseResult.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/item/ItemAuthoringParser$SyntaxError.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/item/ItemPackLoader.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/item/ItemPackLoader$LoadResult.class': 'rims-data',
    'io/github/shir0tak1na/rims/services/item/ItemDefinitionRejectedException.class': 'rims-services',
    'io/github/shir0tak1na/rims/services/item/RimsItemFactory.class': 'rims-services',
    'io/github/shir0tak1na/rims/services/item/RimsItemIdentityCodec.class': 'rims-services',
    'io/github/shir0tak1na/rims/services/item/RimsItemIdentityCodec$Decoded.class': 'rims-services',
    'io/github/shir0tak1na/rims/services/item/RimsItemIdentityCodec$Decoded$Absent.class': 'rims-services',
    'io/github/shir0tak1na/rims/services/item/RimsItemIdentityCodec$Decoded$Bad.class': 'rims-services',
    'io/github/shir0tak1na/rims/services/item/RimsItemIdentityCodec$Decoded$Ok.class': 'rims-services',
    'io/github/shir0tak1na/rims/services/item/RimsItemMatcher.class': 'rims-services',
    'io/github/shir0tak1na/rims/services/item/RimsItemRegistry.class': 'rims-services',
    'io/github/shir0tak1na/rims/services/item/RimsItemRegistry$CompiledItem.class': 'rims-services',
    'io/github/shir0tak1na/rims/services/item/RimsItemService.class': 'rims-services',
    # Loot table v2 contracts: stack-size ranges and the catalog + counts identity.
    'io/github/shir0tak1na/rims/api/loot/CountRange.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/loot/LootTable.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/loot/LootTable$DrawResult.class': 'rims-api',
    # Loot entry modifiers v1: draw-time enchantment, durability and presentation recipes.
    'io/github/shir0tak1na/rims/api/loot/LootModifier.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/loot/LootModifier$EnchantRandomly.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/loot/LootModifier$SetEnchantments.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/loot/LootModifier$SetDamage.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/loot/LootModifier$SetComponents.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/loot/LootModifier$EnchantCurse.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/loot/LootModifierRules.class': 'rims-api',
    'io/github/shir0tak1na/rims/core/LootModifierApplier.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/LootModifierApplier$Applied.class': 'rims-core',
    # L-01/L-02 (loot review): one failure kind per skipped enchantment modifier and the
    # authoritative global curse set, so a skip names its reason and the one-curse rule uses
    # minecraft:curse instead of only the authored #rims:curse group.
    'io/github/shir0tak1na/rims/core/EnchantOutcome.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/LootModifierApplier$CurseSet.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/LootModifierApplier$Skip.class': 'rims-core',
    # Loot pool authoring v1/v2: strict parser, tags, directory loader, publish host and starter pack.
    'io/github/shir0tak1na/rims/core/LootStarterPack.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsLootCommands.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsLootFormat.class': 'rims-core',
    # P3 feedback colour layer: the tone -> vanilla colour mapping shared by the command surface.
    'io/github/shir0tak1na/rims/core/RimsFeedback.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsFeedback$Tone.class': 'rims-core',
    # Tick scheduler v1: pure-Java deterministic tick chain plus the core mount points and /rimsticks.
    'io/github/shir0tak1na/rims/api/schedule/TickContext.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/schedule/TickHandle.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/schedule/TickReport.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/schedule/TickScheduler.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/schedule/TickScheduler$Context.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/schedule/TickScheduler$OnceTask.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/schedule/TickScheduler$PeriodicTask.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/schedule/TickTask.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/schedule/TickTaskStatus.class': 'rims-api',
    'io/github/shir0tak1na/rims/core/RimsTickCommands.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsTickFormat.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsTickHost.class': 'rims-core',
    # PUBB match flow v1: pure-Java state machine in rims-api, wiring and /pubbflow in rims-core.
    'io/github/shir0tak1na/rims/api/match/MatchAlert.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/match/MatchFlow.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/match/MatchState.class': 'rims-api',
    'io/github/shir0tak1na/rims/core/RimsFlowCommands.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsFlowFormat.class': 'rims-core',
    # PUBB minimal round orchestration v1: pure-Java roster, office and the /pubbgame command.
    'io/github/shir0tak1na/rims/api/match/MatchRoster.class': 'rims-api',
    'io/github/shir0tak1na/rims/api/match/MatchRoster$Outcome.class': 'rims-api',
    # Read-only roster view (M-03): the office publishes this instead of the mutable roster.
    'io/github/shir0tak1na/rims/api/match/MatchRosterView.class': 'rims-api',
    # Death -> elimination v1: pure-Java phase gate plus the Fabric AFTER_DEATH / AFTER_RESPAWN wiring.
    'io/github/shir0tak1na/rims/api/match/EliminationRules.class': 'rims-api',
    'io/github/shir0tak1na/rims/core/RimsEliminationService.class': 'rims-core',
    # Elimination chain v2 (M-01/M-02): one entry for a death, /pubbgame eliminate and a live leave.
    'io/github/shir0tak1na/rims/core/EliminationOutcome.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/EliminationOutcome$Kind.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsEliminationChain.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsEliminationEffects.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsEliminationService$ServerEffects.class': 'rims-core',
    # Respawn correction (live-server bug): an eliminated participant is re-hidden and re-parked at
    # the arena spectator spawn instead of staying where the respawn screen put them.
    'io/github/shir0tak1na/rims/core/RimsEliminationService$PlayerRespawnEffects.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsRespawnEffects.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsRespawnRecovery.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsRespawnRecovery$Outcome.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsParticipantIds.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsMatchCommands.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsMatchFormat.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsMatchOffice.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsMatchOffice$Result.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsMatchOffice$LeaveKind.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsMatchOffice$LeaveResult.class': 'rims-core',
    # Arena dimension + teleport v1: pure placement constants/count plus the Fabric-facing service.
    'io/github/shir0tak1na/rims/core/RimsArenaPlacement.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsArenaPlacement$Spawn.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsArenaService.class': 'rims-core',
    # Arena hygiene v1: pure spawn-platform geometry, the immutable reset report and the reset.
    'io/github/shir0tak1na/rims/core/RimsArenaPlatform.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsArenaPlatform$Cell.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/ResetReport.class': 'rims-core',
    # Mapgen v0: pure layout/state machine/report/format plus the Fabric-facing structure placement.
    'io/github/shir0tak1na/rims/core/BuildReport.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/LoadedTemplate.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/MapgenPass.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/MapgenState.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsMapgenFormat.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsMapgenLayout.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsMapgenLayout$Slot.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsMapgenService.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/SlotOutcome.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/SlotOutcome$Stage.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/SlotOutcome$Status.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/StructurePlacer.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/StructurePlacer$BoundTemplate.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/TemplateSize.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/TemplateSource.class': 'rims-core',
    # PUBB HUD v1 (slice B): boss-bar presentation, membership sync and /pubbhud.
    'io/github/shir0tak1na/rims/core/RimsHudCommands.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsHudFormat.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsHudHost.class': 'rims-core',
    'io/github/shir0tak1na/rims/data/loot/LootCategory.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/loot/LootPackLoader.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/loot/LootPackLoader$Expanded.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/loot/LootPackLoader$LoadResult.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/loot/LootPoolParser.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/loot/LootPoolParser$EntryDraft.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/loot/LootPoolParser$EntryDraft$Item.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/loot/LootPoolParser$EntryDraft$Pool.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/loot/LootPoolParser$EntryDraft$Tag.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/loot/LootPoolParser$PoolDraft.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/loot/LootTags.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/loot/LootTags$Result.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/loot/LootTier.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/loot/LootPoolParser$JArray.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/loot/LootPoolParser$JLiteral.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/loot/LootPoolParser$JNumber.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/loot/LootPoolParser$JObject.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/loot/LootPoolParser$JString.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/loot/LootPoolParser$JsonReader.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/loot/LootPoolParser$JsonValue.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/loot/LootPoolParser$ParseResult.class': 'rims-data',
    'io/github/shir0tak1na/rims/data/loot/LootPoolParser$SyntaxError.class': 'rims-data',
    'io/github/shir0tak1na/rims/services/loot/LootCatalogHost.class': 'rims-services',
    'io/github/shir0tak1na/rims/services/loot/LootCatalogHost$LoadReport.class': 'rims-services',
    'io/github/shir0tak1na/rims/services/loot/LootCatalogHost$ReloadResult.class': 'rims-services',
    'io/github/shir0tak1na/rims/services/loot/LootCatalogHost$Source.class': 'rims-services',
    # First activated game module: PUBB interference inventory rules and server-thread Fabric adapter.
    'io/github/shir0tak1na/rims/games/pubb/PubbGameModule.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/items/PubbInventory.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/items/PubbInventory$Stack.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/items/PubbInventory$ErodeOutcome.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/items/PubbInventory$CorruptOutcome.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/items/PubbInventory$InsertOutcome.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/items/PubbInterferenceTools.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/items/PubbInterferenceRules.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/items/PubbInterferenceRules$Tool.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/items/PubbInterferenceRules$AttackResult.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/items/PubbInterferenceRules$QilinResult.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/items/PubbInterferenceRules$DisarmResult.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/items/PubbPlayerInventory.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/runtime/PubbInterferenceAdapter.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/runtime/PubbInterferenceAdapter$ToolResolver.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/runtime/PubbInterferenceAdapter$Applied.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/runtime/PubbInterferenceAdapter$1.class': 'rims-pubb',
    # Interference round gate: the weapons only fire between two alive participants inside rims:arena
    # while the round is playing, so the pure gate lives in rims-api next to EliminationRules.
    'io/github/shir0tak1na/rims/api/match/PubbAttackGate.class': 'rims-api',
    # Arena round trip: pre-arena snapshot store, ordered restore and their server-side port.
    'io/github/shir0tak1na/rims/core/RimsArenaSnapshotStore.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsArenaSnapshotStore$Snapshot.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsArenaSnapshotStore$ItemPlacement.class': 'rims-core',
    # Restore progress (inventory safety review C-01/C-10): the four phases a held record can be in,
    # which is what makes an interrupted restore resumable instead of lost.
    'io/github/shir0tak1na/rims/core/RimsArenaSnapshotStore$Phase.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsArenaRestore.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsArenaRestore$Effects.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsArenaRestore$Step.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsArenaRestore$Outcome.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsArenaService$ArenaRestoreEffects.class': 'rims-core',
    # Arena entry v1 (live-server defects): the order of one entry with its own verdict record, the
    # teleport outcome that logs the place read back afterwards, and the two server-side adapters.
    'io/github/shir0tak1na/rims/core/RimsArenaRestore$Summary.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsArenaEntry.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsArenaEntry$Participant.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsArenaEntry$Result.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsArenaTeleport.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsArenaTeleport$Place.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsArenaTeleport$Mover.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsArenaTeleport$Outcome.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsArenaService$ArenaMover.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsArenaService$LiveEntry.class': 'rims-core',
    # Inventory image v2 (armour/off-hand isolation): the 41 slot round trip - capture all 41,
    # empty all 41, hand all 41 back - and the two types that describe where a stack went.
    'io/github/shir0tak1na/rims/core/RimsArenaInventory.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsArenaInventory$Slots.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsArenaInventory$Restored.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsArenaService$LiveInventory.class': 'rims-core',
    # Durable snapshots (review N-01/C-02, A-06): one NBT archive in the world folder, its versioned
    # loader/quarantine, and the two payload codecs (item stacks live, strings for the file test).
    'io/github/shir0tak1na/rims/core/RimsArenaSnapshotArchive.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsArenaSnapshotArchive$LoadResult.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsArenaSnapshotArchive$PayloadCodec.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsArenaSnapshotArchive$ItemImageCodec.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsArenaSnapshotArchive$StringImageCodec.class': 'rims-core',
    # R-002 strict decoding: an image decode is either an image or a reason, a record is loaded,
    # skipped or rejected, and a rejected record is preserved instead of being restored empty.
    'io/github/shir0tak1na/rims/core/RimsArenaSnapshotArchive$Decoded.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsArenaSnapshotArchive$Admission.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsArenaSnapshotArchive$Decision.class': 'rims-core',
    # R-001 projectile weapon attribution: the weapon that fired a projectile, recorded per shot.
    'io/github/shir0tak1na/rims/games/pubb/items/PubbProjectileWeapons.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/items/PubbProjectileWeapons$Shot.class': 'rims-pubb',
    # S2-B: the per-server PUBB runtime owner and its lifecycle (created at SERVER_STARTED, closed at
    # SERVER_STOPPING, never inherited by a reloaded server).
    'io/github/shir0tak1na/rims/games/pubb/runtime/PubbRuntime.class': 'rims-pubb',
    # S3 first layer: the legacy 31-module registry and the deterministic (seeded) build plan the
    # executor will consume.
    'io/github/shir0tak1na/rims/games/pubb/map/PubbMapModules.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/map/PubbMapModules$Module.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/map/PubbMapPlan.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/map/PubbMapPlan$Slot.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/map/PubbMapPlan$Rotation.class': 'rims-pubb',
    # D3-b: the transcribed indoor loot points and the tick-budgeted build state machine.
    'io/github/shir0tak1na/rims/games/pubb/map/PubbIndoorPoints.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/map/PubbIndoorPoints$Point.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/map/PubbMapBuild.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/map/PubbMapBuild$Phase.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/map/PubbMapBuild$Sink.class': 'rims-pubb',
    # D5: the container recipes transcribed from the legacy tier tables and the pure fill model.
    'io/github/shir0tak1na/rims/games/pubb/loot/PubbLootRecipes.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/loot/PubbLootRecipes$Tier.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/loot/PubbLootRecipes$Metal.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/loot/PubbLootRecipes$Recipe.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/loot/PubbLootDistributor.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/loot/PubbLootDistributor$ItemDraw.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/loot/PubbLootDistributor$PoolDraw.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/loot/PubbLootDistributor$Fill.class': 'rims-pubb',
    # D6: the ring geometry (fixed point x1000, odd sizes, anchored planner, linear shrink).
    'io/github/shir0tak1na/rims/games/pubb/zone/PubbZonePlan.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/zone/PubbZonePlan$Ring.class': 'rims-pubb',
    # D6: the confirmed out-of-zone damage model (time + distance, both capped, total 400%).
    'io/github/shir0tak1na/rims/games/pubb/zone/PubbZoneExposure.class': 'rims-pubb',
    # D6-c: the ring timeline and the per-player damage accumulation.
    'io/github/shir0tak1na/rims/games/pubb/zone/PubbZoneRun.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/zone/PubbZoneRun$Phase.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/zone/PubbZoneDamage.class': 'rims-pubb',
    # D3-c: the Minecraft half of the build and the host that owns it for one server run.
    'io/github/shir0tak1na/rims/games/pubb/runtime/PubbMapWorldSink.class': 'rims-pubb',
    # Synthetic switch-map class the compiler emits for the enum switch in rotationOf.
    'io/github/shir0tak1na/rims/games/pubb/runtime/PubbMapWorldSink$1.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/core/RimsMapBuildHost.class': 'rims-core',
    # D6-c: the zone host (timeline tick, out-of-zone damage, particle redraw).
    'io/github/shir0tak1na/rims/core/RimsZoneHost.class': 'rims-core',
    # D6: the bombardment and final-drop state machines plus their world host.
    'io/github/shir0tak1na/rims/games/pubb/zone/PubbBombRun.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/zone/PubbBombRun$State.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/zone/PubbBombRun$Kind.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/zone/PubbBombRun$Drop.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/zone/PubbFinalDrops.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/zone/PubbFinalDrops$Kind.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/zone/PubbFinalDrops$Drop.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/core/RimsBombHost.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsBombHost$1.class': 'rims-core',
    # D7: the seven rockets - rules, host and the vanilla-arrow carrier.
    'io/github/shir0tak1na/rims/games/pubb/rocket/PubbRocketRules.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/rocket/PubbRocketRules$Type.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/rocket/PubbRocketRules$Rule.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/rocket/PubbCobwebRules.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/rocket/PubbCobwebRules$Offset.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/core/PubbRocketHost.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/PubbRocketHost$1.class': 'rims-core',
    # D7-d: the four traps - rules, field model and World host.
    'io/github/shir0tak1na/rims/games/pubb/trap/PubbTrapRules.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/trap/PubbTrapRules$Type.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/trap/PubbTrapField.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/trap/PubbTrapField$Trap.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/trap/PubbTrapField$Viewer.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/games/pubb/trap/PubbTrapField$Triggered.class': 'rims-pubb',
    'io/github/shir0tak1na/rims/core/RimsTrapHost.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsTrapHost$1.class': 'rims-core',
    # D5-c: the world half of the loot fill (shulker box + drawn stacks) and its placement record.
    'io/github/shir0tak1na/rims/core/RimsLootChestHost.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsLootChestHost$Placed.class': 'rims-core',
    # Synthetic switch-map class for the tier switch.
    'io/github/shir0tak1na/rims/core/RimsLootChestHost$1.class': 'rims-core',
    # D6: the world border of the arena, driven from the zone plan (visual of the ring).
    'io/github/shir0tak1na/rims/core/PubbZoneBorder.class': 'rims-core',
    # D6: the particle ring, the visual for vanilla clients that needs no wall.
    'io/github/shir0tak1na/rims/core/PubbZoneVisual.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/PubbZoneVisual$Style.class': 'rims-core',
    # Opening readiness (review A-05): PREPARE every participant, then COMMIT or ABORT with rollback.
    'io/github/shir0tak1na/rims/core/RimsMatchReadiness.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsMatchReadiness$Verdict.class': 'rims-core',
    'io/github/shir0tak1na/rims/core/RimsMatchReadiness$Outcome.class': 'rims-core',
}

# Only these first-party resources may accompany classes in the installable Mod JAR.
REQUIRED_RESOURCES = {
    'io/github/shir0tak1na/rims/core/starter-items/emt_launcher.json': 'rims-core',
    'io/github/shir0tak1na/rims/core/starter-items/coin.json': 'rims-core',
    'io/github/shir0tak1na/rims/core/starter-items/stacked_ticket.json': 'rims-core',
    'io/github/shir0tak1na/rims/core/starter-items/pollution_sword.json': 'rims-core',
    'io/github/shir0tak1na/rims/core/starter-items/erosion_sword.json': 'rims-core',
    'io/github/shir0tak1na/rims/core/starter-items/tidy_master.json': 'rims-core',
    'io/github/shir0tak1na/rims/core/starter-items/corruption_sword.json': 'rims-core',
    'io/github/shir0tak1na/rims/core/starter-items/qilin_bow.json': 'rims-core',
    'io/github/shir0tak1na/rims/core/starter-items/disarm_rod.json': 'rims-core',
    'io/github/shir0tak1na/rims/core/starter-loot/pubb_interference.json': 'rims-core',
    'io/github/shir0tak1na/rims/core/starter-loot/tags.json': 'rims-core',
    'io/github/shir0tak1na/rims/core/starter-loot/demo_colors.json': 'rims-core',
    'io/github/shir0tak1na/rims/core/starter-loot/draw.json': 'rims-core',
}

# Bundled datapack resources: the corrected enchantment groups the loot modifiers reference. A
# Fabric Mod JAR's data/ directory is loaded as a server datapack, so these files ship unpacked.
REQUIRED_DATA_RESOURCES = {
    'data/rims/tags/enchantment/weapon.json': 'rims-core',
    'data/rims/tags/enchantment/pickaxe.json': 'rims-core',
    'data/rims/tags/enchantment/shovel.json': 'rims-core',
    'data/rims/tags/enchantment/hoe.json': 'rims-core',
    'data/rims/tags/enchantment/axe.json': 'rims-core',
    'data/rims/tags/enchantment/bow.json': 'rims-core',
    'data/rims/tags/enchantment/crossbow.json': 'rims-core',
    'data/rims/tags/enchantment/trident.json': 'rims-core',
    'data/rims/tags/enchantment/mace.json': 'rims-core',
    'data/rims/tags/enchantment/armor.json': 'rims-core',
    'data/rims/tags/enchantment/helmet.json': 'rims-core',
    'data/rims/tags/enchantment/boots.json': 'rims-core',
    # 2027-01-02: the legacy tables enchanted fishing rods through #rims:fishing_rod, which the frozen
    # set did not have; shipping it clears the last unmapped enchant group (18 -> 17 unmapped).
    'data/rims/tags/enchantment/fishing_rod.json': 'rims-core',
    'data/rims/tags/enchantment/curse.json': 'rims-core',
    # Arena dimension: the frozen datapack's rims:arena preset, its dimension type and its world clock.
    'data/rims/dimension/arena.json': 'rims-core',
    'data/rims/dimension_type/arena.json': 'rims-core',
    'data/rims/world_clock/arena.json': 'rims-core',
    # Mapgen v0: the four frozen legacy colour structures, copied byte for byte from
    # _legacy/world_pubb_structure/*.nbt and loadable as rims:blue|green|red|yellow.
    'data/rims/structure/blue.nbt': 'rims-core',
    'data/rims/structure/green.nbt': 'rims-core',
    'data/rims/structure/red.nbt': 'rims-core',
    'data/rims/structure/yellow.nbt': 'rims-core',
    # D3: the legacy 31-module map registry, copied byte for byte from main:data/pubb/structure/*.nbt
    # so the executor can place pubb:<name> without an external datapack.
    'data/pubb/structure/brich.nbt': 'rims-pubb',
    'data/pubb/structure/cherry.nbt': 'rims-pubb',
    'data/pubb/structure/desertld.nbt': 'rims-pubb',
    'data/pubb/structure/desertlu.nbt': 'rims-pubb',
    'data/pubb/structure/desertrd.nbt': 'rims-pubb',
    'data/pubb/structure/desertru.nbt': 'rims-pubb',
    'data/pubb/structure/dragon.nbt': 'rims-pubb',
    'data/pubb/structure/endfield.nbt': 'rims-pubb',
    'data/pubb/structure/glacierld.nbt': 'rims-pubb',
    'data/pubb/structure/glacierlu.nbt': 'rims-pubb',
    'data/pubb/structure/glacierrd.nbt': 'rims-pubb',
    'data/pubb/structure/glacierru.nbt': 'rims-pubb',
    'data/pubb/structure/iceground.nbt': 'rims-pubb',
    'data/pubb/structure/jungle.nbt': 'rims-pubb',
    'data/pubb/structure/kindom.nbt': 'rims-pubb',
    'data/pubb/structure/mangrovelt.nbt': 'rims-pubb',
    'data/pubb/structure/mangrovert.nbt': 'rims-pubb',
    'data/pubb/structure/mountain.nbt': 'rims-pubb',
    'data/pubb/structure/mushroom.nbt': 'rims-pubb',
    'data/pubb/structure/ocean.nbt': 'rims-pubb',
    'data/pubb/structure/pond.nbt': 'rims-pubb',
    'data/pubb/structure/sand.nbt': 'rims-pubb',
    'data/pubb/structure/snowdin.nbt': 'rims-pubb',
    'data/pubb/structure/spruce.nbt': 'rims-pubb',
    'data/pubb/structure/stoneshore1.nbt': 'rims-pubb',
    'data/pubb/structure/swampld.nbt': 'rims-pubb',
    'data/pubb/structure/swamplu.nbt': 'rims-pubb',
    'data/pubb/structure/swamprd.nbt': 'rims-pubb',
    'data/pubb/structure/swampru.nbt': 'rims-pubb',
    'data/pubb/structure/volcano.nbt': 'rims-pubb',
    'data/pubb/structure/white.nbt': 'rims-pubb',
}


def parse_manifest(raw: bytes) -> dict[str, str]:
    text = raw.decode('utf-8').replace('\r\n', '\n').replace('\r', '\n')
    unfolded: list[str] = []
    for line in text.split('\n'):
        if line.startswith(' ') and unfolded:
            unfolded[-1] += line[1:]
        elif line:
            unfolded.append(line)
    attrs: dict[str, str] = {}
    for line in unfolded:
        key, sep, value = line.partition(':')
        if sep:
            attrs[key.strip()] = value.strip()
    return attrs


def check_metadata(mod: dict, errors: list[str]) -> None:
    expected = {
        'schemaVersion': 1,
        'id': EXPECTED_ID,
        'version': EXPECTED_VERSION,
        'name': 'RIMS',
        'environment': 'server',
        'license': 'UNLICENSED',
    }
    for key, wanted in expected.items():
        if mod.get(key) != wanted:
            errors.append(f'fabric.mod.json {key}: expected {wanted!r}, got {mod.get(key)!r}')
    serialized = json.dumps(mod, ensure_ascii=False)
    if '${' in serialized:
        errors.append('fabric.mod.json contains an unresolved template placeholder')
    entrypoints = mod.get('entrypoints', {})
    if entrypoints != {'main': [EXPECTED_ENTRYPOINT]}:
        errors.append(f'unexpected entrypoints: {entrypoints!r}; only the main RimsCore entrypoint is allowed')
    depends = mod.get('depends', {})
    for key in ('fabricloader', 'minecraft', 'java', 'fabric-api'):
        if key not in depends:
            errors.append(f'fabric.mod.json depends is missing {key!r}')
    if mod.get('mixins'):
        errors.append('packaging must not ship mixin configurations')


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument('jar', type=Path)
    parser.add_argument('report_dir', type=Path)
    args = parser.parse_args()
    errors: list[str] = []
    jar = args.jar
    if not jar.is_file():
        print(f'ERROR: Mod JAR not found: {jar}', file=sys.stderr)
        return 2
    args.report_dir.mkdir(parents=True, exist_ok=True)
    report: dict = {
        'checkedAtUtc': datetime.now(timezone.utc).isoformat(),
        'artifact': jar.name,
        'expected': {'modId': EXPECTED_ID, 'version': EXPECTED_VERSION, 'minecraft': EXPECTED_MC, 'loader': EXPECTED_LOADER, 'loom': EXPECTED_LOOM},
        'checks': []
    }
    def check(name: str, ok: bool, detail: str) -> None:
        report['checks'].append({'name': name, 'passed': bool(ok), 'detail': detail})
        if not ok:
            errors.append(f'{name}: {detail}')

    siblings = sorted(p.name for p in jar.parent.glob('*.jar'))
    check('single-jar-in-libs', siblings == [jar.name], f'build/libs JARs: {siblings}')
    payload = jar.read_bytes()
    report['sha256'] = hashlib.sha256(payload).hexdigest()
    report['bytes'] = len(payload)
    try:
        with zipfile.ZipFile(jar) as archive:
            bad = archive.testzip()
            check('zip-integrity', bad is None, 'all entries pass CRC check' if bad is None else f'corrupt entry: {bad}')
            names = archive.namelist()
            files = [n for n in names if not n.endswith('/')]
            mods = [n for n in files if n.rsplit('/', 1)[-1] == 'fabric.mod.json']
            check('exactly-one-fabric-mod-json', mods == ['fabric.mod.json'], f'entries: {mods}')
            mod = json.loads(archive.read('fabric.mod.json').decode('utf-8')) if 'fabric.mod.json' in files else {}
            check_metadata(mod, errors)
            for name in sorted(set(REQUIRED_RESOURCES)):
                check('resource:' + name, name in files, 'present')
            for name in sorted(set(REQUIRED_DATA_RESOURCES)):
                check('data-resource:' + name, name in files, 'present')
            for name in sorted(set(REQUIRED_CLASSES)):
                check('class:' + name, name in files, 'present')
            own_prefix = 'io/github/shir0tak1na/rims/'
            own_classes = {n for n in files if n.startswith(own_prefix) and n.endswith('.class')}
            unlisted_classes = sorted(own_classes - set(REQUIRED_CLASSES))
            check('no-unlisted-first-party-classes', not unlisted_classes, f'unlisted: {unlisted_classes}')
            own_resources = {n for n in files if n.startswith(own_prefix) and not n.endswith('.class')}
            unlisted_resources = sorted(own_resources - set(REQUIRED_RESOURCES))
            check('no-unlisted-first-party-resources', not unlisted_resources, f'unlisted: {unlisted_resources}')
            # Both data roots are pinned: rims/ carries the runtime data pack, pubb/ the frozen PUBB
            # map structures the D3 executor places (decided 2027-01-02: ship them inside the jar).
            bundled_data = {n for n in files if n.startswith(('data/rims/', 'data/pubb/'))}
            unlisted_data = sorted(bundled_data - set(REQUIRED_DATA_RESOURCES))
            check('no-unlisted-bundled-data-resources', not unlisted_data, f'unlisted: {unlisted_data}')
            check('bundled-first-party-classes', True, f'{len(files)} file entries inspected; {len(own_classes)} pinned classes, {len(own_resources)} pinned resources and {len(bundled_data)} pinned data resources')
            allowed = ('io/github/shir0tak1na/rims/', 'data/rims/', 'data/pubb/', 'META-INF/',
                       'fabric.mod.json')
            unexpected = [n for n in files if not n.startswith(allowed)]
            check('no-foreign-or-legacy-runtime-files', not unexpected, f'unexpected entries: {unexpected}')
            nested = [n for n in files if n.endswith('.jar')]
            check('no-nested-jars', not nested, f'nested jars: {nested}')
            old_namespace = [n for n in files if n.startswith('rims_mcgameserver/') or n.endswith('.mcfunction')]
            check('no-template-or-datapack-runtime', not old_namespace, f'unexpected legacy entries: {old_namespace}')
            report['entries'] = sorted(files)
            manifest = parse_manifest(archive.read('META-INF/MANIFEST.MF')) if 'META-INF/MANIFEST.MF' in files else {}
            for key, wanted in (('Fabric-Minecraft-Version', EXPECTED_MC), ('Fabric-Loader-Version', EXPECTED_LOADER), ('Fabric-Loom-Version', EXPECTED_LOOM), ('Fabric-Mapping-Namespace', 'official')):
                check('manifest:' + key, manifest.get(key) == wanted, f'expected {wanted!r}, got {manifest.get(key)!r}')
            report['manifest'] = manifest
            report['metadata'] = mod
            report['classCount'] = len([n for n in files if n.endswith('.class')])
    except (zipfile.BadZipFile, OSError, ValueError, KeyError) as exc:
        errors.append(f'cannot inspect JAR: {exc}')
    report['passed'] = not errors
    report['errors'] = errors
    (args.report_dir / 'packaging-report.json').write_text(json.dumps(report, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    lines = ['# RIMS Packaging Report', '', f'- Artifact: `{jar.name}`', f'- SHA-256: `{report.get("sha256", "n/a")}`', f'- Size: {report.get("bytes", 0)} bytes', f'- Result: **{"PASS" if report["passed"] else "FAIL"}**', '', '| Check | Result | Detail |', '|---|---|---|']
    lines += [f'| {c["name"]} | {"PASS" if c["passed"] else "FAIL"} | {c["detail"].replace("|", "/")} |' for c in report['checks']]
    lines += ['', f'Packaged classes: {report.get("classCount", "n/a")}']
    if errors:
        lines += ['', '## Errors'] + [f'- {e}' for e in errors]
    (args.report_dir / 'packaging-report.md').write_text('\n'.join(lines) + '\n', encoding='utf-8')
    print(f'Packaging verification {"PASSED" if report["passed"] else "FAILED"}: {jar} sha256={report.get("sha256")}')
    for error in errors:
        print('ERROR: ' + error, file=sys.stderr)
    return 0 if report['passed'] else 1


if __name__ == '__main__':
    raise SystemExit(main())
