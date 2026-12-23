# 报名大厅受理：等一切就位后进 state 6，倒计时由计划管理器驱动
# 老存档里没有 cfg_lobby（cfg/default 只在首次写入），这里兜底成 60 秒，与 PUBB 一致
execute unless score cfg_lobby swon_cfg matches 10.. run scoreboard players set cfg_lobby swon_cfg 60
scoreboard players set #state swon_state 6
scoreboard players operation plan_ticks rims_plan = cfg_lobby swon_cfg
scoreboard players operation plan_ticks rims_plan *= #20 swon_tmp
scoreboard players operation #lobby_timer swon_tmp = plan_ticks rims_plan
scoreboard players set #lobby_clock swon_tmp 0
scoreboard players set #map_warn swon_tmp 0
# 大厅等待：拉回等待区、清背包、切冒险（PUBB 同款）
function swon:lobby/gather
function swon:ui/setup
tellraw @a [{"text":"[天弃之子] 报名开始：","color":"aqua"},{"text":"[点这里报名]","color":"green","click_event":{"action":"run_command","command":"/function swon:join"}},{"text":" 倒计时结束自动发车，房主可用 /function swon:start 立即发车、/function swon:stop 取消。","color":"gray"}]
title @a title {"text":"天弃之子 · 报名","color":"dark_aqua","bold":true}
title @a subtitle {"text":"等待区报名中","color":"aqua"}
# 报名期间顺手把场地图铺好（沿用 PUBB 模块）；没建完时倒计时会先等它
# 每局重建（设计案 一局流程 6「下局重建地图」）：上一局的洪水/熔岩/地震痕迹与木桶一并清掉
tellraw @a {"text":"[天弃之子] 正在生成场地图（沿用 PUBB 模块，约 20 秒）…","color":"yellow"}
