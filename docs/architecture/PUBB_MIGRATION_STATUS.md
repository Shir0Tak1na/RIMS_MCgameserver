# PUBB 迁移状态（切片 1：六件干扰武器对齐）

> 更新日期：2027-01-01（Asia/Shanghai）　分支：`feat/pubb-migration`（仅本地，未 push）
> 结论：旧数据包 6 件干扰武器已全部移植到 Fabric 模组并统一 id 与规则语义；尚未做双人实机 PvP 验证。

## 1. 已落地的六件武器

| 物品 id | 中文名 | 载体 | 触发 | 规则 | 槽位域 |
|---|---|---|---|---|---|
| `rims:interfere_pollution` | 污染之剑 | `iron_sword` | 近战命中 | 给予 1 片 `light_gray_stained_glass_pane`（`max_stack_size=1`），满包掉落 | 36 |
| `rims:interfere_erosion` | 侵蚀 | `stone_sword` | 近战命中 | 随机起点环形游标，销毁首个非空槽 1 个单位并保留组件 | 36 |
| `rims:interfere_shuffler` | 整理大师 | `stone_sword` | 近战命中 | 12 次随机两槽交换，只换位置不改组件 | 36 |
| `rims:interfere_qilin` | 麒麟弓 | `bow` | 箭矢命中 | 随机起点环形游标，首个命中 `#pubb:qilin_disarmable` 的整叠销毁 | 40（含护甲，不含副手） |
| `rims:interfere_corruption` | 腐化 | `golden_sword` | 近战命中 | 随机 1 件转灵魂沙/灵魂土（各 50%），多件只转 1 个 | 36 |
| `rims:interfere_disarm` | 除你武器 | `breeze_rod` | 近战命中 | 销毁目标主手+副手；命中后攻击者主手清空（消耗自身） | 主手 + 副手 |

旧端口 id（`rims:pubb/pollution_sword` 等）仍被 `PubbInterferenceRules.fromItemId` 接受为别名，但新落盘的作者定义统一使用 `rims:interfere_*`，与冻结数据包的战利品表 id 一致。

## 2. 本切片修正的旧偏差

| 项 | 旧端口 | 现状（对齐数据包） |
|---|---|---|
| 武器数量 | 4 | 6（补`qilin`、`disarm`） |
| 物品 id | `rims:pubb/*_sword` | `rims:interfere_*`（保留别名） |
| 污染方块 | `gray_stained_glass_pane` | `light_gray_stained_glass_pane` + `max_stack_size=1` |
| 整理大师载体 | `stick` | `stone_sword` |
| 整理语义 | 18 组不相交置换 | 12 次随机单对交换（= `shuffler_go`） |
| 麒麟弓 | 缺失 | 40 格扫描 + `qilin_disarmable` 集合 |
| 除你武器 | 缺失 | 主副手清除 + 攻击者消耗 |

## 3. 验证证据（本地）

- 门禁：`clean build verifyModuleBoundaries verifyPackaging`，JDK 25（Temurin 25.0.5.1），`BUILD SUCCESSFUL`。
- 测试：**114/114** 通过（0 失败/错误/跳过）；pubb 模块新增/改写麒麟弓、缴械、交换、槽位域用例。
- 边界：`RFM-006 OK: 17 declared project dependency edges checked.`
- 打包：`Packaging verification PASSED`，产物 `modules/rims-core/build/libs/rims-0.1.0-m0.jar`。

### 3.1 双人实机验证（2027-01-01）

两名真实玩家（Sh1noMio、RyuTak1）在同一隔离服实战，六件武器全部至少触发一次：

| 武器 | 触发次数 | 观察 |
|---|---:|---|
| 侵蚀 | 27 | `effect=erode` |
| 整理大师 | 7 | `effect=tidy_master` |
| 腐化 | 5 | `effect=corrupt`，受害背包出现 2 灵魂沙 + 1 灵魂土（3 次命中） |
| 麒麟弓 | 5 | `effect=qilin_disarm`，销毁 5 个可缴械整叠 |
| 污染之剑 | 3 | `effect=pollute`，受害背包出现 3 片 `light_gray_stained_glass_pane` 且 `max_stack_size: 1` |
| 除你武器 | 1 | `effect=disarm` |

v1.1 组件在实机 NBT 中确认：`minecraft:enchantments` 有 sharpness 1 / sharpness 3 / knockback 3，`minecraft:unbreakable` 5 件，麒麟弓 `minecraft:max_damage: 8` 且射击后 `minecraft:damage: 2`（原版弓射击自动扣耐久，因此“命中未扣耐久”不成立）。

原始日志摘录：[pubb-interference-live-20270101.log](evidence/pubb-interference-live-20270101.log)。

## 4. 已知缺口（诚实记录）

1. ~~作者格式 v1 无法表达附魔、不可破坏、最大耐久~~ → **已由 Item Authoring v1.1 解决**（`enchantments` / `unbreakable` / `maxDamage`，见 [ITEM_AUTHORING_V1](ITEM_AUTHORING_V1.md)）；六件干扰武器定义已补齐附魔与耐久。
2. ~~麒麟弓命中未扣自身耐久~~ → **实机已证明由原版弓射击扣耐久**（`damage: 2` / `max_damage: 8`）；无需额外代码。
3. 战利品管线未移植：`tools/build_loot.py` → `loot_source/pubb` → 543 张 `loot_table` 的生成语义仍在旧 tag 里。
4. ~~未移植 tick 调度器~~ → 已落地 `api.schedule.TickScheduler`（确定性 `(phase,id)` 排序、一次性延迟、失败隔离、512/4096 上限），并按旧 `rims:tick` 顺序注册 **16 条链**为 interval 1 的骨架（其中 `pubb:game/flow` 已接对局状态机，其余只计数，玩法未接；状态机见 [MATCH_FLOW_V1](MATCH_FLOW_V1.md)）。仍未移植：`/schedule` 延迟链语义、killfeed/stats/hud/rank、zone/mapgen、projectile/trap/bomb/drop、cfg 按钮。
5. **未做双人实机 PvP 验证**：需要两名真实 26.4.1 客户端同服；当前只有单元测试与打包门禁。

## 5. 下一批顺序

1. Item Authoring v1.1：`enchantments` / `unbreakable` / `maxDamage`（解阻塞 6 件武器与 17 件扩展物品）。
2. 战利品管线：先把 `build_loot.py` 的档位/类别/权重语义搬成 Java 或数据资源，保证 6 件干扰 + 7 火箭 + 4 陷阱可从池中获得。
3. tick 调度器与 PUBB 状态机（`load` 的 objectives → 附件/组件）。
4. 7 火箭与 4 陷阱的共用弹头与效果。
5. killfeed/stats/hud 展示层。
6. 双人实机 PvP 验证与证据归档。

## 6. 参考

- 详细盘点：[`_migration_reports/pubb_legacy_inventory.md`](../../_migration_reports/pubb_legacy_inventory.md)（工作区，未入库）
- 设计需求：[`_migration_reports/pubb_design_requirements.md`](../../_migration_reports/pubb_design_requirements.md)（工作区，未入库）
- 现有实现：[`_migration_reports/pubb_current_impl.md`](../../_migration_reports/pubb_current_impl.md)（工作区，未入库）