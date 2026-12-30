# RIMS Fabric 构建基线（M0 本地实测）

> 日期：2026-12-30（Asia/Shanghai）  
> 验证代码：`6bbe665a89d9224cdde0778fe2fa4a1c9c5f4717828ee592353477e8dd8f073d` + wrapper 兼容修复 `bef1b2cce1e867645817d90f0e19c9bb5148561da68273aeff09fe2c5ddb522e`  
> 状态：**本地候选组合构建、无玩家 Dedicated Server 与真实 26.4.1 客户端直连均已通过；最终版本锁定 / RFM-004 全场景关闭仍待后续验收，不提前宣称完成。**

## 1. 候选版本与来源

| 项 | 固定值 | 来源与核对 | 本地实测状态 |
|---|---|---|---|
| Minecraft Java | `26.4.1` | `https://piston-meta.mojang.com/mc/game/version_manifest_v2.json` 查询时 `latest.release` / `latest.snapshot` 均为 `26.4.1`，类型 release | 服务端实际启动并状态查询返回 `26.4.1`、协议 `779` |
| Java Toolchain | `25`，本机 Temurin `25.0.5.1+2-LTS` | VS Code Red Hat Java 扩展自带 JDK（含 javac/jar）：`D:/MovedFromC/.vscode/extensions/redhat.java-1.59.0-win32-x64/jre/25.0.5.1-win32-x86_64` | `./gradlew --version`、编译、单测、Dedicated Server 全部通过。默认 PATH 的 Java 17 **不能**用于本构建 |
| Gradle Wrapper | `9.9.4` | `gradle/wrapper/gradle-wrapper.properties` 指向官方 `https://services.gradle.org/distributions/gradle-9.9.4-bin.zip`；`gradle-wrapper.jar` SHA-256 `621008afc4f5d59357fcf06ffa644dd5aade5e091bdc363742710445f73cdaf8` | `./gradlew --version` 显示 Gradle 9.9.4，launcher JVM 25.0.5.1 |
| Fabric Loom | `1.20.2` | `https://maven.fabricmc.net/net/fabricmc/fabric-loom/maven-metadata.xml`：`release=1.20.2`，查询时 `latest=1.20-SNAPSHOT`；选用 release，未照抄模板的 SNAPSHOT | 构建成功，产物 manifest `Fabric-Loom-Version: 1.20.2` |
| Fabric Loader | `0.20.1` | `https://meta.fabricmc.net/v2/versions/loader/26.4.1` 对应 `net.fabricmc:fabric-loader:0.20.1`，`stable=true` | 服务端日志 `Loading Minecraft 26.4.1 with Fabric Loader 0.20.1`；manifest `Fabric-Loader-Version: 0.20.1` |
| Fabric API | `0.170.1+26.4.1` | `https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/maven-metadata.xml` 查询时 `latest=release=0.170.1+26.4.1`；从官方 Maven 下载到隔离服务端，JAR SHA-256 `f12968c58ba86ada3840f3cab59db7e695974498b7aa85f7b8c759201a1f977b` | 服务端日志列入 `fabric-api 0.170.1+26.4.1`；仅作前置依赖，M0 未调用其游戏 API |
| Mappings | `official` | 模板未声明 Yarn；Loom manifest `Fabric-Mapping-Namespace: official` | 当前自有模块无 Minecraft 类型引用、无 Mixin；官方命名空间已验证，其他命名体系未试验 |
| JUnit Jupiter | `5.11.4` | Maven Central，仅 `testImplementation`；platform launcher 由 BOM/默认版本对齐 | `rims-api` 2 项、`rims-core` 1 项，共 3/3 通过 |

版本全部固定在 `gradle.properties` / wrapper 配置，没有 Gradle `+` 动态版本。Fabric API 的 `+26.4.1` 是精确版本字符串内的构建元数据，不是动态范围。

## 2. 本地构建结果

```bash
export JAVA_HOME='/d/MovedFromC/.vscode/extensions/redhat.java-1.59.0-win32-x64/jre/25.0.5.1-win32-x86_64'
export PATH="$JAVA_HOME/bin:$PATH"
cd _rims_repo
./gradlew clean build verifyPackaging --no-daemon --console=plain
```

- 最终结果：`BUILD SUCCESSFUL in 9s`，`23 actionable tasks: 23 executed`，configuration cache reused；早先冷构建曾于 23s / 13s 通过。
- `rims-api:test`：`RimsIdentityTest` 2 tests，0 failures/errors；`rims-core:test`：`RimsCoreTest` 1 test，0 failures/errors。
- 唯一安装产物：`modules/rims-core/build/libs/rims-0.1.0-m0.jar`，6296 bytes，SHA-256 `110ee387053f52de8aafb9047e88e77e258ae236aa7e5792b4f88dbbedc2dc5b`。两次独立 clean build 得到同一 SHA-256。
- 详见 [打包报告](evidence/m0-packaging-report.md) 与 [机器可读报告](evidence/m0-packaging-report.json)。

### RFM-004 当前打包事实

- 仅 `:modules:rims-core` 应用 Loom 并产出一个根 `fabric.mod.json`；`rims-api/services/persistence/data` 是纯 Java 子项目，当前用 marker/identity 类证明类文件真实合入。
- `jar` 任务显式合并四个自有子项目输出；校验确认 6 个 `.class` 全在唯一 JAR 中，无嵌套 JAR、无旧模板类、无 `.mcfunction`。
- `runtimeClasspath` 含 `fabric-loader:0.20.1`、`fabric-api:0.170.1+26.4.1` 与四个 project 依赖；第三方库不打包进自有 JAR。
- 结论与未覆盖部分见 [RFM-004 Spike 报告](RFM-004_LOOM_SPIKE.md)。

## 3. Dedicated Server 实测

隔离目录：`D:\down.minecraft\versions\26.3-Fabric 0.20.1\_rims_fabric_m0_server`（不修改用户 26.3 / 26.4.1 客户端及存档）。

- 启动环境：Temurin 25.0.5.1；`java -Xms256M -Xmx1024M -Dfile.encoding=UTF-8 -jar fabric-server-launcher.jar nogui`。
- 官方 Fabric server launcher：`https://meta.fabricmc.net/v2/versions/loader/26.4.1/0.20.1/2.0.1/server/jar`，102282 bytes，SHA-256 `4915a5af8af1ee618b7a7efc7d8cb9fb123fa1675e5cc77faea2876d362903ed`；首次运行下载 Minecraft 26.4.1 服务端及库。
- `mods/` 仅：`fabric-api-0.170.1+26.4.1.jar`、RIMS 上述 SHA 的 JAR。配置仅本机 `127.0.0.1:25579`、`online-mode=true`、视图距离 4、空玩家、测试用 `eula=true`。
- 2026-12-30T10:24:58Z 启动（含首次下载/安装），东八区约 18:25:12 开始加载游戏；`readySeconds=24.471`，服务端自身 `Done (1.775s)!`；`exitCode=0`。
- 日志证明：`Loading Minecraft 26.4.1 with Fabric Loader 0.20.1`；Loading 44 mods 列表含 `rims 0.1.0-m0`、`fabric-api 0.170.1+26.4.1`；`RimsCore.onInitialize` 输出 `RIMS core initialized: modId=rims, namespace=rims, modules=[rims-api, rims-services, rims-persistence, rims-data]`。
- 网络层：harness 以 Minecraft Server List Ping 握手查询 `127.0.0.1:25579`，返回 `version.name=26.4.1`、`protocol=779`、`players.online=0,max=5`、MOTD `RIMS Fabric M0 Smoke Test`；控制台 `list` 响应 `There are 0 of a max of 5 players online:`；随后 `stop` 正常保存世界与退出。
- 无 ERROR/FATAL；仅 4 行 JDK/JOML `sun.misc.Unsafe` 弃用警告（第三方库，非 RIMS 启动失败）。
- 原始证据：[烟雾 JSON](evidence/m0-dedicated-smoke-report.json)、[控制台日志](evidence/m0-dedicated-console.log)。

### 3.1 实机客户端直连（总负责人验收）

- 2026-12-30 18:40 左右负责人告知：26.4.1 Fabric-Vanilla 实例正在运行，PCL 已检测到放入客户端的 `rims-0.1.0`（对应构建 `rims-0.1.0-m0.jar`，6296 bytes）。公开直连地址为 `127.0.0.1:25579`，独立测试服按同一最终源码/构建运行。
- 首次 18:42:17 正版 UUID `1334961f-2909-4ef9-ae72-260213eccb23` 完成认证后被服务器自身 `white-list=true` 拒绝；将 `Sh1noMio` 加入**仅该本地测试服**白名单后重试。这是测试配置问题，不修改 RIMS 代码或安全策略。
- 18:42:59 重新认证；18:43:02 `Sh1noMio[/127.0.0.1:56046] logged in with entity id 15 at (-328.5, 70.0, 93.5)`、`Sh1noMio joined the game`；18:43:16 控制台 `list` 返回 `There are 1 of a max of 5 players online: Sh1noMio`。负责人确认 **“Passed.”**
- 18:43:25 控制台 `stop`；服务器记录 `Sh1noMio lost connection: Server closed`、`Sh1noMio left the game`、保存玩家/世界，进程退出码 0，监听端口仅余 TIME_WAIT。会话期间无 ERROR/FATAL；唯一运行时 WARN 是首次被白名单拒绝时原版 `handleDisconnection() called twice`。
- 原始证据：[实机会话服务端控制台](evidence/m0-live-client-console.log)，90 行，SHA-256 `a2b19f458fa2c38382a811a3a2da0fe0d814659fec6bffc849c1b5c09ccdf0ea`（含正版 UUID/本地测试服白名单记录，仅本地留档）。
- **结论边界**：通过的是“真实 26.4.1 客户端直接连接并完成登录/保持在线/由服务器正常断开”的 M0 交互验收。客户端实例里已放置并被 PCL 识别的 RIMS JAR 仍在，不能宣称已做“完全不放 RIMS JAR 的纯 Vanilla 客户端”对照；也未测试游戏内视觉/玩法（M0 本来无业务）。RIMS 此 JAR 的 `environment=server` 且客户端连接成功，支持服务端模组方向，但严格纯原版对照可在后续补测。

## 4. 未完成门禁 / 限制

- **无 RIMS JAR 的严格纯 Vanilla 客户端对照未做**：本次负责人客户端为 Fabric-Vanilla 26.4.1 实例且 PCL 检测到 RIMS JAR；真实连接通过见 §3.1，不将二者混为同一证据。
- 本机为 Windows 11、已有 Gradle 缓存的热依赖环境，不是干净 CI runner；`.github/workflows/build.yml` 已编写但尚未在 GitHub 实际执行，无远端 CI 结果。
- `E:\githubREPO\rims_fabric_construct` 模板原有构建只留下问题报告且无 `build/libs`，本结论不依赖其构建成功；只参考/复制了候选配置与 wrapper，Loom 从 SNAPSHOT 改为 release 后在本仓库实测。
- 未验证非 official mappings、Mixin/access widener、资源包生成、客户端 bundle、MC 类型在子模块的编译与 `namedElements` 替换；不声称 RFM-004 全部备选路径已验收。
- 因此依赖组合可复现地固定用于 M0，但不作为最终发布版本锁定；RFM-002 候选记录仍需按上述剩余门禁补齐。
