# RIMS Fabric 构建基线（Phase 1 工程门禁实测）

> **历史范围说明（2026-12-31 更新）：** 本文是 2026-12-30 Phase 1 的实测快照，4 项测试、6,392 bytes JAR、6 条依赖边与“风险 Spike 未做”等均为当时状态。其后生产 JAR、测试数与7条声明依赖边已更新，最新版本文义务以 [v3.2 状态矩阵与治理索引](../governance/README.md) 及当前 `fabric/rewrite` 为准；独立复核与 Phase 3 门禁状态不由本文推断。

> 日期：2026-12-30（Asia/Shanghai）  
> 工程代码提交：`03cad777e19763f5dd4ba29d93a4016c73ad1ccd0aa832b1219eea4b9580a428`（旧版纯 Java 打包为 `bef1b2cc`，M0 原提交 `6bbe665`）  
> 状态：**构建、4 项单测、模块边界、打包、Dedicated Server、fresh clone 构建与回归烟雾均通过。GitHub Actions 未推送/未远端执行；发布基线未冻结。**

## 1. 固定版本与官方来源

| 项 | 固定值 | 来源 / 核对 | 实测 |
|---|---|---|---|
| Minecraft Java | `26.4.1` | Mojang `version_manifest_v2.json` 查询时 latest.release/snapshot 均 26.4.1 | 服务端启动，状态协议返回 version.name=26.4.1、protocol=779 |
| Java Toolchain | `25`；本机 Temurin `25.0.5.1+2-LTS` | VS Code 自带完整 JDK：`D:/MovedFromC/.vscode/extensions/redhat.java-1.59.0-win32-x64/jre/25.0.5.1-win32-x86_64` | 编译/单测/服务端通过；默认 PATH java17 不适用 |
| Gradle Wrapper | `9.9.4` | wrapper properties 官方 `https://services.gradle.org/distributions/gradle-9.9.4-bin.zip`；wrapper jar SHA-256 `621008afc4f5d59357fcf06ffa644dd5aade5e091bdc363742710445f73cdaf8` | `./gradlew --version` Gradle 9.9.4，JVM 25.0.5.1；仅修补 MSYS APP_HOME cygpath 调用并设 +x |
| Fabric Loom | `1.20.2` | `https://maven.fabricmc.net/net/fabricmc/fabric-loom/maven-metadata.xml` release=1.20.2；未用模板 SNAPSHOT | manifest `Fabric-Loom-Version: 1.20.2`；应用到 rims-core 与 rims-api |
| Fabric Loader | `0.20.1` | `https://meta.fabricmc.net/v2/versions/loader/26.4.1`，stable=true | Loader 日志 0.20.1；manifest 同 |
| Fabric API | `0.170.1+26.4.1` | Fabric Maven metadata latest=release=0.170.1+26.4.1；官方下载 JAR SHA-256 `f12968c58ba86ada3840f3cab59db7e695974498b7aa85f7b8c759201a1f977b` | Loader 列表加载；rims-api 测试编译/加载其 Event/ServerLifecycleEvents 类型；仅为外部依赖，不打包 |
| Mappings | `official` | 模板未声明 Yarn；manifest Fabric-Mapping-Namespace: official | 在 rims-api 编译真实 net.minecraft.resources.Identifier 并调用成功；未验证其它映射 |
| JUnit Jupiter | `5.11.4` | Maven Central，仅测试 | 4/4 通过 |

无 Gradle `+` 动态版本；Fabric API 字符串里的 `+26.4.1` 是精确构建元数据。

## 2. 一键门禁与产物

```bash
export JAVA_HOME='/d/MovedFromC/.vscode/extensions/redhat.java-1.59.0-win32-x64/jre/25.0.5.1-win32-x86_64'
export PATH="$JAVA_HOME/bin:$PATH"
cd _rims_repo
./gradlew clean build verifyModuleBoundaries verifyPackaging --no-daemon --console=plain
```

- 主工作树：`BUILD SUCCESSFUL in 11s`，25 tasks executed，configuration cache reused；从本地全新 clone `_rfm005_clean_checkout_20261230`（HEAD 03cad777，38 受控文件）同样通过：`BUILD SUCCESSFUL in 18s`，退出码 0。Gradle 依赖缓存为本机既有热缓存，不是空缓存 runner。
- 测试：`FabricApiTypeAvailabilityTest` 1、`RimsIdentityTest` 2、`RimsCoreTest` 1，共 4/4；Identifier 测试真实执行 `Identifier.fromNamespaceAndPath("rims", path)`，证明 Loom 子模块编译和运行时类路径。
- 唯一安装产物 `modules/rims-core/build/libs/rims-0.1.0-m0.jar`：6392 bytes，SHA-256 `e5cf6a3f7fc3905fe961f95b89d666a01b25d09785278754d1d4e1343df9800f`。主树/fresh clone/测试服安装件一致，6 个自有 class、唯一根 fabric.mod.json、无嵌套 JAR/旧运行时。
- `rims-api/build/libs/rims-api-0.1.0-m0.jar` 是中间模块，不是 Mod，无 fabric.mod.json，不应安装。
- 报告：[打包 md](evidence/m0-packaging-report.md)、[json](evidence/m0-packaging-report.json)；详细见 [PHASE1_STATUS](PHASE1_STATUS.md)、[RFM-004](RFM-004_LOOM_SPIKE.md)。

## 3. 真实 Dedicated Server 与客户端

### 3.1 无玩家烟雾 / 回归

- 隔离目录 `D:/down.minecraft/versions/26.3-Fabric 0.20.1/_rims_fabric_m0_server`；仅本机 127.0.0.1:25579，官方 launcher `https://meta.fabricmc.net/v2/versions/loader/26.4.1/0.20.1/2.0.1/server/jar`（102282 bytes，SHA-256 `4915a5af8af1ee618b7a7efc7d8cb9fb123fa1675e5cc77faea2876d362903ed`）。
- 原 M0 JAR `110ee387…c2dc5b`（6296 bytes）首次冷启动含下载 ready 24.471s，Done 1.775s；JVM 参数 `-Xms256M -Xmx1024M -Dfile.encoding=UTF-8 -jar fabric-server-launcher.jar nogui`。
- RFM-004 后新 JAR `e5cf6a3f…9800f` 重跑烟雾 PASS：ready 9.867s，退出码 0；真实启动日志、RIMS 初始化 marker、状态查询与正常 stop 见 [烟雾报告](evidence/m0-dedicated-smoke-report.json)、[烟雾控制台](evidence/m0-dedicated-console.log)。
- 全新本地 clone 的 JAR 又在新建目录 `_rfm005_fresh_server_20261230` 用 JDK25 重跑成功：ready 13.231s，Done 1.692s，退出码 0；该目录首次因环境误用 Java17 的启动尝试已退出，随后成功运行，非完整冷下载计时。见 [报告](evidence/rfm005-fresh-server-smoke-report.json)、[日志](evidence/rfm005-fresh-server-console.log)。
- 日志仅有 JDK/JOML `sun.misc.Unsafe` 弃用警告；无 ERROR/FATAL。Server List Ping 返回版本 26.4.1/protocol 779，`list` 响应，`stop` 保存退出。

### 3.2 负责人实机直连（前一 M0 构建的验收）

- 2026-12-30 18:41 测试服启动；18:42:17 正版账号 `Sh1noMio`（UUID `1334961f-2909-4ef9-ae72-260213eccb23`）认证后被测试服自身 `white-list=true` 拒绝。仅将账号加入隔离测试服白名单，不改 RIMS 源码/生产配置。
- 18:43:02 服务端记录 `Sh1noMio[/127.0.0.1:56046] logged in with entity id 15 at (-328.5, 70.0, 93.5)`、`Sh1noMio joined the game`；18:43:16 `list`：1/5 在线；负责人确认 **“Passed.”**。18:43:25 `stop`，记录 lost connection: Server closed、left the game，保存世界，退出码 0，无监听。
- 原始证据：[实机控制台](evidence/m0-live-client-console.log)，SHA-256 `a2b19f458fa2c38382a811a3a2da0fe0d814659fec6bffc849c1b5c09ccdf0ea`（本地含正版 UUID/白名单记录）。
- **口径边界**：该次客户端为 MC26.4.1 Fabric-Vanilla 实例，PCL 已检测到放入客户端的 `rims-0.1.0`（对应前一构建 6296 bytes / `110ee387…`）；是实机连接成功证据，不是“移除 RIMS JAR 的严格纯原版对照”。后续新 JAR `e5cf6a3f…` 只新增 Identifier 方法/测试和构建门禁，已重跑真实服务端，但没有重新做客户端交互测试；仍不宣称新 JAR 已由客户端复验。

## 4. 未完成 / 限制

- GitHub Actions `.github/workflows/build.yml` 已含 `verifyModuleBoundaries` 与 Dedicated Server smoke，本地 YAML 解析通过；未推送，无远端 CI 结果。
- RFM-004 限定 official server-only、无 Mixin/AccessWidener/客户端源集/资源包/数据生成的高级场景已验证；不能外推到这些未测配置。
- RFM-005/006 本地证据成立；正式远端 CI 与字节码/ArchUnit 级检查未完成。截至本文原始快照（2026-12-30 Phase 1）RFM-007..014 风险 Spike 尚未完成；其后已有独立 Spike 分支/报告，但截至 v3.2 状态矩阵均待独立复核，Phase 3 继续 **CLOSED**。现状见 [治理索引](../governance/README.md)，不由历史快照覆盖。
- 依赖组合稳定用于 Phase 1 工程候选，后续发布版本锁定仍需负责人批准与实际远端 CI/纯原版对照等门禁。
