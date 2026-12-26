# GitHub Issue #15 核查记录：空投 artifact 复合捆绑包

- 状态：**尚未完成，不应标记 complete**。
- 已改善：旧的 4 条松散等权独立 offer（16 萤石粉、8–16 根箭单独盖神器章）不再存在；最终 `offer/carepackage/artifact.json` 为 34 个等权结果，C4 与 SSG 8000 都以捆绑条目出现，无游离的 `minecraft:arrow` 顶层 offer。
- 残余阻断：最终表仍用 `minecraft:group` 承载 C4 的 `respawn_anchor + glowstone_dust` 和 `bow + pubb:artifact/showcase/ssg_8000_arrows_artifact`。在真实原版 26.3 无头服务端的最小试探中，`minecraft:group`（及 `sequence`）每次 roll 只返回一个子项，`alternatives` 取首项；因此运行时仍可能只得到锚或弓，丢失配套萤石粉/箭。该结论与本次非金属材料修复时实测的运行时行为一致。
- `data/pubb/loot_table/artifact/showcase/ssg_8000.json` 静态模板也仍是 group。
- 建议修法：改用本次已验证的双 pool 被引用辅助表（一个 pool 产主干神器、另一 pool 产配套消耗品），同时更新 `tools/check_loot.py` 中要求两个 group 的旧断言，并做真实服务端掉落采样。
- 相关代码：[tools/build_loot.py](../../tools/build_loot.py) 的 `stamp_artifact_tree` / `artifact_core_entries`、[tools/check_loot.py](../../tools/check_loot.py) 的 `check_artifacts_rockets`、[最终修复记录中的运行时结论](../修复记录_战利品原材料逐件异色_2026-12-26.md)。
