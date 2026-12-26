# GitHub Issue #16 完成记录：特殊物品移出 tint 配方

- 状态：已完成。
- 通缉令（`rims_wanted`）不再进入 `tint/**`；最终仅作为 `offer/{rare,epic,legendary}/tactic.json` 的独立功能物品及 `item/wanted_poster.json` 模板存在。
- 30 级随机附魔书不再进入 tint：`grep -R enchant_with_levels data/pubb/loot_table/tint` 无命中；三档 `tint/material/<tier>/book.json` 只引用普通/异色书模板，书模板来自纯普通 `minecraft:book`。
- 火焰附加干海带从 tint 异色候选移出：`data/pubb/loot_table/tint/food/rare/dried_kelp.json` 中它是独立的 `weight:1` 直出项，保留 `fire_aspect` 与原自定义名；普通/异色干海带条目均不含 `fire_aspect`。
- 相关实现：[tools/build_loot.py](../../tools/build_loot.py) 中 `build_tint_material_helpers`（仅 16 种底材）与 `build_tint_food`（rare 火焰附加干海带单独直出）；[最终修复记录](../修复记录_战利品原材料逐件异色_2026-12-26.md)。
