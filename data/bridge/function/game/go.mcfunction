scoreboard players set state br_state 3
# 真正入场（倒计时结束）才接管全局 gamerule，避免报名大厅期间提前改写服主设置
function bridge:gamerule/acquire
# 一局一次：伤害追溯的本局累计从零开始（进球复位不清，那是同一局）
function trace:reset
# 文案来源重指回战桥（pubb:load 在 rims:load 末尾，会把 cfg 指回 pubb:kf）
function bridge:trace_adapt/load
# 兜底：直开模式入场前也先退出自定义物品栏编辑态并还原主世界背包
execute as @a[tag=rims_layout_editing] at @s run function rims:layout/cancel_silent
# 入场：倒计时结束这一 tick 才把人从主世界拉进场地维度（to_red/to_blue 里含传送与出生点）
execute in minecraft:overworld as @a[tag=br_red,tag=!br_alive,gamemode=survival] run function bridge:player/to_red
execute in minecraft:overworld as @a[tag=br_red,tag=!br_alive,gamemode=adventure] run function bridge:player/to_red
execute in minecraft:overworld as @a[tag=br_blue,tag=!br_alive,gamemode=survival] run function bridge:player/to_blue
execute in minecraft:overworld as @a[tag=br_blue,tag=!br_alive,gamemode=adventure] run function bridge:player/to_blue
execute as @a[tag=br_red,tag=br_alive] run tellraw @s {"text":"[战桥] 你在红队。","color":"red"}
execute as @a[tag=br_blue,tag=br_alive] run tellraw @s {"text":"[战桥] 你在蓝队。","color":"blue"}
gamemode survival @a[tag=br_red]
gamemode survival @a[tag=br_blue]
execute as @a[tag=br_alive] run function bridge:kit/give

scoreboard players operation timer br_time = time_limit br_cfg
scoreboard players operation timer br_time *= #20 br_tmp
scoreboard players operation #max br_tmp = timer br_time
execute if score time_limit br_cfg matches 0 run scoreboard players set timer br_time 0
execute if score time_limit br_cfg matches 0 run scoreboard players set #max br_tmp 1
scoreboard players set #lock br_tmp 0
scoreboard players set #ui br_tmp 0
title @a actionbar {"text":"GO!","color":"green","bold":true,"extra":[{"text":" · ","color":"dark_gray"},{"text":"冲进对方基地的 3x3 洞口得分","color":"gray"}]}
function bridge:ui/update
# cue 2：游戏开始
function rims:music/bridge_start
