# RIMS Fabric Server Mod

R.I.M.S 的 Fabric 服务端模组工作树。旧 Datapack 已冻结为历史基线；本分支从空历史开始，不加载旧 `.mcfunction`、scoreboard 或 storage。

## 当前状态（2026-12-30）

- 当前分支：`fabric/rewrite`（orphan，本地 `main` 与远端 `origin/main` 保持旧 Datapack，不推送）。
- 旧版冻结 tag：`legacy-datapack-frozen-26.4.1` → `7f72172b4ccf6f9d7c16f18638948ec51303335283142043152d0d35ce502313`。
- 最新验证提交：`bef1b2cce1e867645817d90f0e19c9bb5148561da68273aeff09fe2c5ddb522e`（第一提交 `6bbe665`）。
- 产品版本：`0.1.0-m0`，Mod ID / namespace：`rims`，环境：`server`。
- 已在本机通过的 M0 切片：Gradle multi-project 空骨架、Java 25 编译、3 个单元测试、单一 JAR 合并与元数据校验、隔离 Fabric Dedicated Server 启动 + RIMS 初始化日志 + 服务器列表协议查询 + 正常 `stop`。
- 2026-12-30 18:43 实机连接：总负责人由 26.4.1 客户端直连 `127.0.0.1:25579` 并确认 `Passed.`；服务端日志记录正版 UUID 校验、`Sh1noMio joined the game`、在线 1/5、正常断开与服务器退出码 0。该客户端所在 Fabric-Vanilla 实例被 PCL 检测到已放置的 `rims-0.1.0` JAR，因此这是真实客户端连接证据，但**不是移除 RIMS JAR 后纯原版客户端的对照测试**。
- 尚未完成：移除 RIMS JAR 的严格纯原版客户端对照、GitHub Actions 远端执行、RFM-004 的后续高级映射场景、RFM-005/006 正式关闭、Phase 2 风险 Spike。因此不宣称整个 Phase 1 已验收关闭，Phase 3 运行时业务未开工。

## 文档入口

- [旧 Datapack 本地冻结记录](docs/legacy/LEGACY_FREEZE.md)
- [版本基线](docs/architecture/BUILD_BASELINE.md)
- [RFM-004 Loom 多项目打包 Spike](docs/architecture/RFM-004_LOOM_SPIKE.md)
- [M0 验证证据](docs/architecture/evidence/m0-packaging-report.md)
- [本地构建与 Dedicated Server 复现](docs/operations/LOCAL_BUILD_AND_SERVER.md)

## 构建

需要 JDK 25。本机 PATH 默认仍是 Java 17，构建前先把 `JAVA_HOME` 指向 VS Code 自带的 Temurin 25（见操作文档）。

```bash
export JAVA_HOME='/d/MovedFromC/.vscode/extensions/redhat.java-1.59.0-win32-x64/jre/25.0.5.1-win32-x86_64'
export PATH="$JAVA_HOME/bin:$PATH"
cd _rims_repo
./gradlew clean build verifyPackaging --no-daemon --console=plain
```

产物只有 `modules/rims-core/build/libs/rims-0.1.0-m0.jar`；它包含 6 个自有类（核心 + 4 个运行时模块的标记/身份类）且只有一个 `fabric.mod.json`。本阶段不包含游戏规则、服务、持久化或任何旧数据包逻辑。

## 分支与远端约束

```text
main  = 旧 Datapack（拉取后 7f72172b，本地 tag 冻结，原样保留）
fabric/rewrite = 新的 Fabric 产品历史（当前检出，全部本地）
```

在总负责人确认新架构实跑验收前，不创建远端 tag、不 push 任何分支。`E:\githubREPO\rims_fabric_construct` 的既有模板仅作参考，未修改。
