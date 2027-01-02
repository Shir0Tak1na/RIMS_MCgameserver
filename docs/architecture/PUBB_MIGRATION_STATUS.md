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
3. 战利品管线：转换器（`tools/loot/convert_legacy_offers.py`）可从 `main` 的冻结 `loot_source/pubb` 重复生成 40 个 v2 池，且 `tools/loot/verify_conversion.py` 会把数字与文档对齐（1465 条目 / 3203 修饰 / 3186 已映射 / 17 未映射 / 0 tag 缺失）；2027-01-02 专用服导入后 `pools=40` 加载成功。仍缺：`set_attributes` 16 项的 v2 表达、`toggle_tooltips` 1 项、以及 40 个池文件是否入库（当前走外部导入流程，见 [LOOT_AUTHORING_V2](LOOT_AUTHORING_V2.md) §8.1）。
4. ~~未移植 tick 调度器~~ → 已落地 `api.schedule.TickScheduler`（确定性 `(phase,id)` 排序、一次性延迟、失败隔离、512/4096 上限），并按旧 `rims:tick` 顺序注册 **16 条链**为 interval 1 的骨架（其中 `pubb:game/flow` 已接对局状态机，其余只计数，玩法未接；状态机见 [MATCH_FLOW_V1](MATCH_FLOW_V1.md)）。仍未移植：`/schedule` 延迟链语义、killfeed/stats/hud/rank、zone/mapgen、projectile/trap/bomb/drop、cfg 按钮。
5. ~~未做双人实机 PvP 验证~~ → **已完成**（2027-01-01，两名真实 26.4.1 客户端，六件武器各至少触发一次，见 §3）。仍未做的实机项：R-001 弹射物归属（发射后换手再命中）见 §7。

## 7. R-001 弹射物归属（2027-01-02）

**问题**：适配器在伤害落地时读攻击者主手，箭矢飞行 1–2 秒内换手会错判——麒麟箭失效，或普通箭命中时因为手上有麒麟弓而误触发缴械。

**修复**：武器身份属于这一发，不属于命中时的手。

- `PubbProjectileWeapons`（纯 Java）：按弹射物 UUID 记录 `{shooter, tool, tick}`，60 秒（1200 tick）后过期，弹射物卸载时删除，服务器重启后为空（弹射物本身也不跨重启）。
- `PubbInterferenceAdapter` 在 `ServerEntityEvents.ENTITY_LOAD` 里只对「刚生成的、owner 是玩家」的弹射物记录武器；无 owner（发射器/骷髅）不记录。
- 命中时 `PubbInterferenceRules.hitTool(projectile, shotTool, handTool)`：弹射物只用记录的武器（没有记录就是普通命中），近战读主手，但麒麟弓只能由弹射物触发。
- 命中时再查一次攻击者门（存活/在场内/对局进行中），所以发射者中途被淘汰或离场后落地的箭是普通命中。

**测试**：`PubbProjectileWeaponsTest`（记录、过期、卸载、并发双人、清理）与 `PubbInterferenceRulesTest` 的 `hitTool` 矩阵（麒麟箭换手仍缴械、普通箭换手不误触发、近战不触发麒麟、非法输入）。实机状态见 §8。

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
**实机（2027-01-02，26.4.1 专用服）**：`RUNNING` 对局内 Sh1noMio 用麒麟弓射两箭并在飞行途中换手，日志两行
`PUBB interference tool=QILIN_BOW attacker=Sh1noMio target=RyuTak1 effect=qilin_disarm drops=0`（14:58:26 / 14:58:33），
RyuTak1 的武器被缴械。命中时主手已不是麒麟弓，效果只能来自发射时记录的身份。

## 8. PUBB 运行时所有者（D2，2027-01-02）

`PubbRuntime` 是 PUBB 每服务器 run 的唯一状态所有者：`SERVER_STARTED` 创建、`SERVER_STOPPING` 幂等关闭，
当前持有 `PubbProjectileWeapons`（R-001 的每发记录）。`PubbInterferenceAdapter` 不再保存静态记录，
三个 Fabric 回调通过 `Supplier<PubbRuntime>` 取当前 run 的实例；`install(...)` 用静态守卫拒绝重复安装
（Fabric 无法注销监听，重复安装会让每次命中触发两遍）。

依赖方向未变：`rims-core` → `games:pubb` → `rims-api`；pubb 不 import core。
合同与静态状态清单见 [PUBB_RUNTIME_SPINE](PUBB_RUNTIME_SPINE.md)。

仍未建立（`MISSING`）：Session、毒圈、轰炸区、陷阱、火箭筒、killfeed/stats 的运行时对象——按批次逐个加入，
不为占位而建空类。
