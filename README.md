# RIMS Fabric Server Mod

R.I.M.S 的 Fabric 服务端模组工作树。旧 Datapack 已冻结为历史基线；`fabric/rewrite` 从空历史开始，不加载旧 `.mcfunction`、scoreboard 或 storage。

## 当前状态（2026-12-30，Phase 1 工程门禁）

- 当前分支 `fabric/rewrite`（orphan，仅本地）；旧 `main` 与远端 `origin/main` 保持旧 Datapack，未 push。
- 旧版本地冻结 tag `legacy-datapack-frozen-26.4.1` → `7f72172b4ccf6f9d7c16f18638948ec51303335283142043152d0d35ce502313`。
- RFM-004 扩大验证提交 `03cad777e19763f5dd4ba29d93a4016c73ad1ccd0aa832b1219eea4b9580a428`：`rims-api` 自身应用 Loom 1.20.2，公开 `RimsIdentity.identifier()` 返回真实 `net.minecraft.resources.Identifier`，编译并单测调用成功；Fabric API 公共 `Event`/`ServerLifecycleEvents` 类型对子项目可见。核心仍合并唯一可安装 JAR。
- RFM-006：`./gradlew verifyModuleBoundaries` 检查全部声明的 project 依赖边（当前 6 条合法）；注入 `rims-services -> rims-persistence` 负向测试时任务以退出码 1 拒绝。
- 当前本地产物 `rims-0.1.0-m0.jar`：6392 bytes，SHA-256 `e5cf6a3f7fc3905fe961f95b89d666a01b25d09785278754d1d4e1343df9800f`；4/4 单测通过；编译/打包/全新本地 clone 构建与全新目录 Dedicated Server 烟雾均通过。
- 真实 26.4.1 客户端直连已由负责人确认 `Passed.`（2026-12-30 18:43），服务端登录/在线/正常断开有日志。该次使用前一构建 `110ee387…c2dc5b`，且客户端实例中 PCL 已检测到 RIMS JAR；当前 `e5cf6a3f…9800f` 已重跑真实服务端烟雾，但未重新请负责人做客户端登录，也不冒称已做无 JAR 的纯原版对照。
- GitHub Actions 工作流已加入边界检查步骤但未推送/未远端执行；RFM-004 限定范围的 Loom 打包路径已验证，Mixin/access widener/客户端开发源集/资源包高级场景未测。Phase 2 的 RFM-007..014 风险 Spike 均尚未通过，Phase 3 运行时业务未开工。

## 文档

- [Phase 1 状态与证据](docs/architecture/PHASE1_STATUS.md)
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

## 分支与远端约束

```text
main           = 旧 Datapack（7f72172b，本地 tag 冻结，原样保留）
fabric/rewrite = 新 Fabric 产品历史（当前检出，全部本地）
```

在总负责人明确批准推送前，不 push、不创建远端 tag。`E:\githubREPO\rims_fabric_construct` 既有模板仅参考，未修改。
