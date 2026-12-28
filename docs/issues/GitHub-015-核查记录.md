# GitHub Issue #15 完成记录：空投 artifact 复合捆绑包

- 状态：**已完成**。修复提交见随后推到 main 的 `fix(pubb): deliver artifact bundles from two real loot pools`。
- 根因：旧实现把 C4（重生锚＋萤石粉）和 SSG 8000（弓＋箭）放在 `minecraft:group` 中；真实原版 26.3 服务端确认 `group` / `sequence` 每次 roll 只产出 **一个**子项，`alternatives` 取首项，因此运行时会丢配套件。
- 修复：新增生成的两池辅助表 `pubb:internal/bundle/c4_artifact` 与 `pubb:internal/bundle/ssg_8000_artifact`，各含两个独立 rolls=1 的 pool：
  - c4_artifact：pool0 `respawn_anchor`（C4，artifact 印章），pool1 `glowstone_dust ×16`；
  - ssg_8000_artifact：pool0 盖章 `bow`（SSG 8000），pool1 引用 `pubb:artifact/showcase/ssg_8000_arrows_artifact`，箭头数量保持原 8–16 随机。
- `offer/carepackage/artifact.json`（34 等权结果）与兼容根 `artifact.json`（24 等权结果）把原来的两个 group 换成两个带权 `minecraft:loot_table` 引用；其余结果与权重不变，不再有顶层游离箭/萤石粉 offer。
- 校验器同步：`tools/check_loot.py` 的 `check_artifacts_rockets` 现在拒绝 artifact 表中的 group 捆绑，强制检查两个双 pool 辅助表、组成件、印章与引用；生成文件 owned internal 计数由 4617 更新为 4619。`build_loot.py --check` 报告 7040 个生成文件与源一致；`check_loot.py` 除既有无关的 `data/fbo/loot_table/kit/wool.json` 项外通过，容量上界保持 rare20/epic22/legendary24/carepackage23。
- 真实原版 26.3 无头服务端运行时抽样：
  - 直接掷 `c4_artifact` 3 次：均掉出 2 个实体——C4(`respawn_anchor`)×1 ＋ 萤石粉×16；
  - 直接掷 `ssg_8000_artifact` 3 次：均掉出 2 个实体——SSG 8000(`bow`)×1 ＋ 箭×9/14/11（8–16 随机正常）；
  - 对 `pubb:offer/carepackage/artifact` 实抽 86 次：C4 命中 2 次、SSG 命中 1 次，均成对掉出；anchor-alone、dust-without-anchor、arrow-without-bow 均为 0。
- 相关实现：[tools/build_loot.py](../../tools/build_loot.py) 的 `artifact_bundle_children` / `artifact_bundle_tables` / `artifact_core_entries`；[tools/check_loot.py](../../tools/check_loot.py) 的 `check_artifacts_rockets`。相关验收背景：[最终修复记录](../修复记录_战利品原材料逐件异色_2026-12-26.md)。
