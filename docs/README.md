# R.I.M.S. 数据包文档

| 文档 | 内容 |
|---|---|
| [名称空间结构](名称空间结构.md) | **现行结构**：四个命名空间各管什么、命名规则、冻结 id、加东西该放哪 |
| [2026-12-14 名称空间重构](名称空间重构_2026-12-14.md) | 本次拆包做了什么、取哪份结构、归档了什么、怎么校验的 |
| [游戏流程与状态机](游戏流程与状态机.md) | 一局的完整链路、状态表、入口、守卫与配置项 |
| [变更记录](CHANGELOG.md) | 按版本记录改动 |
| [2026-12-12 流程修复说明](修复说明_2026-12-12.md) | 本次逐文件改了什么、为什么 |
| [2026-12-13 战桥分队修复说明](修复说明_战桥分队_2026-12-13.md) | 战桥开局分队重写、新配置项与验证步骤 |
| [2026-12-13 战桥审计报告](审计报告_战桥_2026-12-13.md) | 战桥全量静态审计（P0/P1/P2 与修复落地记录） |
| [回归测试清单](回归测试清单.md) | 开服前/改包后按表验证 |
| [推送指引](推送指引.md) | 如何把这些改动推到 GitHub 仓库 |

## 快速入口

- 开一局：`/function pubb:game/run`（跳过大厅，建完图就进）
- 大厅开局：`/function pubb:start`（60 秒倒计时 + 后台建图）
- 中止：`/function pubb:stop`
- 看状态：`/function pubb:game/status`；看建图/失败详情：`/function pubb:diag`
- 配置菜单：`/function pubb:cfg`
- 战桥：`/function bridge:start`（分队规则见 `README_bridge_colorparty.md`）；中止 `/function bridge:stop`
- 色盲派对：`/function colorparty:start`；中止 `/function colorparty:stop`

## 版本

当前版本：**0.7.0**（2026-12-14，名称空间重构）。版本号在 `data/rims/function/load.mcfunction` 的进服播报里。
