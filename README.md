# RIMS Fabric Server Mod

R.I.M.S 的 Fabric 服务端模组工作树。旧 Datapack 已冻结为历史基线；`fabric/rewrite` 从空历史开始，不加载旧 `.mcfunction`、scoreboard 或 storage。

## 当前状态（2026-12-30，Runtime Data Contracts v1 冻结 / Phase 2 基础）

- 本地集成分支 `fabric/rewrite`（orphan，仅本地）；旧 `main`、`origin/main` 与本地冻结 tag 均未动，仍无 push / 远端 tag。
- **Runtime Data Contracts v1 正式冻结**于 `rims-api` 的 `io.github.shir0tak1na.rims.api.runtime`：类型化 `ConfigSnapshot`、加权/嵌套 `LootCatalog`、`DefinitionBundle`、线程安全发布与未来实例 pin 的 `DefinitionRegistry`、四槽 `RuntimeDataVersion` 语法载体、每实例 `InstanceRandom`，以及 18 个稳定校验码/路径。详见 [Runtime Data Contracts v1](docs/architecture/RUNTIME_DATA_CONTRACTS_V1.md)。
- 本次新增 13 个生产源文件、6 个契约测试类；43 个新测试加既有 4 个，**生产 47/47 通过**。完整门禁通过：RFM-006 6 条声明依赖边合法；打包 37 项检查通过、26 个自有 class（其中 20 个新 runtime class）、错误 0。
- 当前本地产物 `rims-0.1.0-m0.jar`：**33,176 bytes，SHA-256 `c555af6d5b75458275129ccca36b75084176672a92607f7f6ef19d46f758e54d`**，取代 Phase 1 的 `e5cf6a3f…9800f`。记录见 [冻结证据摘要](docs/architecture/evidence/runtime-data-v1-evidence.txt)。
- 新 JAR 已安装到原隔离空服并用 Java 25 重跑真实 Fabric Dedicated Server 烟雾：PASS，ready 9.303s，Loader 确认 `rims 0.1.0-m0`、RIMS 初始化标记、状态 26.4.1 无玩家、正常 `stop` 退码 0；[报告](docs/architecture/evidence/runtime-data-v1-dedicated-smoke-report.json)、[控制台](docs/architecture/evidence/runtime-data-v1-dedicated-console.log)。这是纯契约层的启动回归，未新增真实客户端登录测试。历史首个真实 26.4.1 客户端直连由负责人确认 `Passed.`，其服务端是早期 `110ee387…c2dc5b` 构建，PCL 已检测到 RIMS JAR；不冒称无 JAR 纯原版对照。
- **RFM-012 原型（限定的工程验证，未合并生产）**：当前独立分支 `spike/rfm-012-item-identity` 仅用原版 `custom_data` 与逐栈 `max_stack_size` 试验物品身份、三态识别和属性校验。JUnit 8/8 重复三次通过；真实 Dedicated Server 自检 12/12 通过；无 RIMS 客户端模组的 26.4.1 客户端实测登录并用三件演示物品完成 7 次 VALID 检查。范围、限制和证据见 [RFM-012 试验报告](docs/spikes/RFM-012_ITEM_IDENTITY.md)；不含正式手写物品加载器、容器/死亡持久性验收或 Phase 3。
- RFM-013 原型保留在独立本地分支 `spike/rfm-013-version-pinning` @ `380e1fd5`（18 项专项测试，不并入生产树）；仅其已验证子集提升为正式契约，**不等于 RFM-013 完整生产集成完成**。当前没有 JSON/文件 IO、实际 reload 命令、游戏实例生命周期、Loot 抽取/LootService、物品/地图目录派生或 Phase 3 运行时业务；完整版 `RuntimeDataVersion` 的 item/map 槽位尚未派生。RFM-007..012、014 等其余 Phase 2 风险仍待验证，Phase 3 继续禁止。
- Phase 1 历史门禁仍有效：RFM-004 限定范围 Loom 多项目/真实 `Identifier` 类型已验证；RFM-006 负向注入曾被拒；Phase 1 的 6392-byte `e5cf…` 仅作历史证据，不再是最新产物。GitHub Actions 未推送、未远端执行，Mixin/access widener 等高级场景未测。

## 文档

- [Runtime Data Contracts v1 正式规范](docs/architecture/RUNTIME_DATA_CONTRACTS_V1.md)
- [Runtime Data Contracts v1 冻结证据摘要](docs/architecture/evidence/runtime-data-v1-evidence.txt)
- [RFM-012 原版载体物品身份试验报告](docs/spikes/RFM-012_ITEM_IDENTITY.md)
- [Phase 1 状态与历史证据](docs/architecture/PHASE1_STATUS.md)
- [RFM-013 版本固定原型报告（独立分支历史）](docs/spikes/RFM-013_VERSION_PINNING.md)
- [模块依赖规则（RFM-006）](docs/architecture/MODULE_DEPENDENCY_RULES.md)
- [RFM-004 Loom 多项目打包 Spike](docs/architecture/RFM-004_LOOM_SPIKE.md)
- [构建基线](docs/architecture/BUILD_BASELINE.md)
- [旧 Datapack 本地冻结记录](docs/legacy/LEGACY_FREEZE.md)
- [本地构建、服务器与候选 CI 最小复现](docs/operations/LOCAL_BUILD_AND_SERVER.md)

## 一键本地门禁

```bash
export JAVA_HOME='/d/MovedFromC/.vscode/extensions/redhat.java-1.59.0-win32-x64/jre/25.0.5.1-win32-x86_64'
export PATH="$JAVA_HOME/bin:$PATH"
cd _rims_repo
./gradlew clean build verifyModuleBoundaries verifyPackaging --no-daemon --console=plain
```

若 Windows Gradle Exec 解析不到 `python`（App Execution Alias），将 `RIMS_PYTHON` 设为真实 `python.exe` 绝对路径或追加 `-PrimsPython=...`；它只供本地门禁脚本使用，不是 Mod 运行时依赖。

## 分支与远端约束

```text
main                           = 旧 Datapack（7f72172b，本地 tag 冻结，原样保留）
fabric/rewrite                 = 新 Fabric 产品历史（含 Runtime Data Contracts v1，全部本地）
spike/rfm-012-item-identity    = 独立本地 RFM-012 物品身份试验（不并入生产构建）
spike/rfm-013-version-pinning  = 独立本地 RFM-013 原型（380e1fd5，不并入生产构建）
```

在总负责人明确批准推送前，不 push、不创建远端 tag。`E:\githubREPO\rims_fabric_construct` 既有模板仅参考，未修改。
