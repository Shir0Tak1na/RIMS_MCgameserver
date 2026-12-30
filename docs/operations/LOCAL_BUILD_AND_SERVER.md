# 本地 M0 构建与 Dedicated Server 复现

## 1. Java 25

机器默认 `java` 是 `C:/Program Files/Java/jdk.17`，不满足 release 25。本次使用 VS Code Red Hat Java 扩展附带的完整 Temurin JDK：

```bash
export JAVA_HOME='/d/MovedFromC/.vscode/extensions/redhat.java-1.59.0-win32-x64/jre/25.0.5.1-win32-x86_64'
export PATH="$JAVA_HOME/bin:$PATH"
java -version   # openjdk 25.0.5.1, Temurin
```

如换机器，请安装 JDK 25 并设置 `JAVA_HOME`；不要把此绝对路径写入源码/CI。

## 2. 构建与门禁

```bash
cd _rims_repo
./gradlew clean build verifyModuleBoundaries verifyPackaging --no-daemon --console=plain
```

- Windows niugit MSYS 的 `cygpath --path --mixed` 会把单个 `APP_HOME` 的盘符冒号当路径列表分隔符，首次报 `Unable to access jarfile D;/...`。已只在 `gradlew` 把 `APP_HOME` 转换改为不带 `--path` 的 `cygpath --mixed`，并设置可执行位；wrapper JAR 和下载的 Gradle 版本未改。
- 成功应看到 `BUILD SUCCESSFUL` 与 `Packaging verification PASSED`；`modules/rims-core/build/libs/` 只应有 `rims-0.1.0-m0.jar`。
- 打包报告写到 `build/reports/rims/packaging-report.json/.md`；单测报告在各模块 `build/reports/tests/test/`。
- 不要用 `jar tf` 替代校验：门禁还检查唯一元数据、版本展开、entrypoint、类存在、无旧运行时、manifest 版本。
- `verifyPackaging` 默认调用 `python`；若 Windows/Gradle Exec 只看到 App Execution Alias 或无法解析真实解释器，可设环境变量 `RIMS_PYTHON` 指向真实 `python.exe`（如本次使用的 `C:/Users/30904/AppData/Local/Programs/Python/Python312/python.exe`），或传 Gradle 属性 `-PrimsPython=...`。该脚本只用 Python 标准库做离线校验，不是 Mod 依赖，也不代表已执行远端 CI。

## 3. 隔离服务端烟雾（无玩家）

本次目录：`D:\down.minecraft\versions\26.3-Fabric 0.20.1\_rims_fabric_m0_server`，与两个客户端实例数据和模组隔开。首次从 Fabric 官方 meta 下载 launcher，由它获取官方 Minecraft 26.4.1 服务端与依赖。

```bash
SRV='/d/down.minecraft/versions/26.3-Fabric 0.20.1/_rims_fabric_m0_server'
mkdir -p "$SRV/mods"
curl -fsSL 'https://meta.fabricmc.net/v2/versions/loader/26.4.1/0.20.1/2.0.1/server/jar' -o "$SRV/fabric-server-launcher.jar"
curl -fsSL 'https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/0.170.1%2B26.4.1/fabric-api-0.170.1%2B26.4.1.jar' -o "$SRV/mods/fabric-api-0.170.1+26.4.1.jar"
cp _rims_repo/modules/rims-core/build/libs/rims-0.1.0-m0.jar "$SRV/mods/"
cp _rims_repo/tools/ci/smoke-server.properties "$SRV/server.properties"
printf 'eula=true\n' > "$SRV/eula.txt"   # 仅隔离测试服，表示接受 Mojang 测试 EULA
python _rims_repo/tools/ci/run_dedicated_smoke.py --server-dir "$SRV" --port 25579 --ready-timeout 300 --stop-timeout 90
```

运行烟雾的同一个 Shell 也必须先执行 §1 的 JDK 25 `JAVA_HOME` / `PATH` 导出；否则 Windows 默认 Java 17 会以 `UnsupportedClassVersionError: ... class file version 69.0` 启动失败。最新手写物品 v1 回归记录见 [证据摘要](../architecture/evidence/item-authoring-v1-evidence.txt)；更早的 Runtime Data Contracts v1 启动回归见 [契约证据摘要](../architecture/evidence/runtime-data-v1-evidence.txt)。

最新物品 v1 服务端实测补充：首次启动会在隔离目录生成 `config/rims/items/{coin,emt_launcher,stacked_ticket}.json`，随后发布 generation 1；这些是运行时可编辑数据，不在 Gradle 构建输出。自动烟雾会覆盖测试目录中的 `m0-smoke-console.log`/`m0-smoke-report.json`，仓库归档副本在 `docs/architecture/evidence/item-authoring-v1-*`。同一最终 JAR 还通过独立 stdin 控制台驱动执行了 `rimsitem list`、`rimsitem reload` 与帮助；该驱动不是自动烟雾脚本的一部分，也不替代真实玩家 `inspect`/`give` 验收。

Harness 行为：`Popen` 启动真实 Fabric Dedicated Server，读取控制台直到 `Done (...)!`；以标准 Minecraft Server List Ping 查询 127.0.0.1:25579；控制台发 `list`；发 `stop`；断言退出码 0、RimsCore marker、Loader 列出 rims、状态返回 26.4.1。写出 `m0-smoke-console.log` 与 `m0-smoke-report.json` 到服务端目录。脚本只用 Python 标准库，Python 不进入 Mod 运行时依赖。

安全与回滚：只运行在独立新目录、绑定 127.0.0.1 测试端口，不复制旧世界、不挂生产数据、不修改旧数据包实例、不 push。停止由控制台 `stop`；如失败，脚本只终止自己启动的进程树。删除测试目录只影响可再生成的服务器；该目录不在 Git 工作树内。

### 手动玩家连接

- `tools/ci/smoke-server.properties` 为隔离空服固定写明 `white-list=false`、`enforce-whitelist=false`，仅用于 127.0.0.1 的自动烟雾；不要把它当生产配置。
- 2026-12-30 首次手动测试目录由旧版本生成过 `white-list=true`，导致空名单拒绝玩家。已在**运行中的本地测试服**通过控制台 `whitelist add Sh1noMio` 即时放行，只写该测试目录的 `whitelist.json`；未改任何正式服务器或源码。重新连接登录与正常断开证据见 [BUILD_BASELINE §3.1](../architecture/BUILD_BASELINE.md)、[实机会话日志](../architecture/evidence/m0-live-client-console.log)。
- 手动测试结束后控制台发送 `stop`，进程退出码 0；未让测试后台进程继续驻留。
