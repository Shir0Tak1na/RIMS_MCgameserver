# 入场钩子（天弃之子）：报名大厅到点 / 房主立即发车 → 按报名名单入场并开局
# 没人报名就交给计划管理器的 abort（swon:lobby/cancel）收场，不把人拖进空场
scoreboard players set #lobby_n swon_tmp 0
execute as @a[tag=swon_participant] at @s if dimension minecraft:overworld run scoreboard players add #lobby_n swon_tmp 1
# 没人报名：交给 abort（swon:lobby/cancel）统一说一次结果
execute if score plan_mode rims_plan matches 1 if score #lobby_n swon_tmp matches ..0 run scoreboard players set plan_reject rims_plan 1
execute if score plan_reject rims_plan matches 1 run return 0
execute if score plan_mode rims_plan matches 1 run tellraw @a [{"text":"[天弃之子] 倒计时结束，发车（","color":"green"},{"score":{"name":"#lobby_n","objective":"swon_tmp"},"color":"aqua"},{"text":" 人）。","color":"green"}]
scoreboard players set #state swon_state 0
function swon:dim/enter
execute in swon:arena run function swon:game/start
# 若 game/start 因人数/入场传送失败或互斥提前返回，确保释放已申请的 swon 侧栏与 bossbar，避免空闲霸屏。
execute if score #state swon_state matches 0 run function swon:ui/cleanup
