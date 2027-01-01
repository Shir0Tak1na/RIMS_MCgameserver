# 中止对局：停掉所有异步链 → 清场 → 把人送回准备区
execute if score state br_state matches 1.. run tellraw @a {"text":"[RIMS] 小游戏进行中，先结束小游戏。","color":"red"}
execute if score state br_state matches 1.. run return 0
execute if score state cp_state matches 1.. run tellraw @a {"text":"[RIMS] 小游戏进行中，先结束小游戏。","color":"red"}
execute if score state cp_state matches 1.. run return 0
# 只有确实允许中止时才停音乐，不能把别的正在运行的小游戏音乐停掉
function rims:music/stop
execute if score state rims_game matches 1..7 run scoreboard players set was_running rims_game 1

# 1) 停掉所有可能还在排队的异步链（建图后半段、物资、空投、计时）
schedule clear pubb:mapgen/step
schedule clear pubb:mapgen/retry
schedule clear pubb:mapgen/clear_step
schedule clear pubb:mapgen/fill_under2
schedule clear pubb:mapgen/fill_under3
schedule clear pubb:mapgen/carve
schedule clear pubb:mapgen/done
schedule clear pubb:mapgen/fill_under4
schedule clear pubb:game/settle
schedule clear pubb:drop/launch
schedule clear pubb:loot/summon_point
schedule clear pubb:loot/place_all
schedule clear pubb:loot/settle
schedule clear pubb:loot/ensure
schedule clear pubb:loot/glow_end
schedule clear pubb:loot/glow_firework_repeat
schedule clear pubb:loot/scan_tick
schedule clear pubb:loot/awarenotice
schedule clear pubb:loot/carepackage/drop
schedule clear pubb:loot/carepackage/place_at
schedule clear pubb:loot/carepackage/ensure
schedule clear pubb:loot/carepackage/glow
schedule clear pubb:loot/carepackage/glow_end
schedule clear pubb:zone/phase_pre
schedule clear pubb:zone/phase0
schedule clear pubb:zone/phase1
schedule clear pubb:zone/phase2
schedule clear pubb:zone/phase3
schedule clear pubb:zone/phase4
schedule clear pubb:zone/phase_end
schedule clear pubb:zone/phase_final
schedule clear pubb:zone/deathmatch/wait
schedule clear pubb:zone/deathmatch/shrink
schedule clear pubb:final/drop
schedule clear pubb:final/tick
schedule clear pubb:final/air_step
schedule clear pubb:damage/clean
execute in pubb:arena run kill @e[type=minecraft:text_display,tag=rims_dmg]
scoreboard players set #bomb_state safe_zone 0
scoreboard players set mg_autostart mapgen 0
scoreboard players set drop_wait rims_drop -1
# 2) 清场：物资箱、空投、安全区与边界、区域内的实体
# 兼容旧存档中途升级：须在 pubb:reset/area（内含 drop/stop 会摘 skydiving）之前归并 pubb_participant
tag @a[tag=alive] add pubb_participant
tag @a[tag=eliminated] add pubb_participant
tag @a[tag=skydiving] add pubb_participant
function pubb:reset/area
# 清场时地图必须还加载着，loot/clear 才能清掉室内点位；清完再卸 forceload
execute in pubb:arena run forceload remove -120 -120 119 119
# 作废本轮建图的完成令牌：即便有漏网的 mapgen/done 被排上，也不会再宣布地图可用
scoreboard objectives add mapgen dummy "MapGen"
scoreboard players add mg_gen mapgen 1

# 2.5) 仅恢复本局参赛者的生命上限与被淘汰状态，绝不误清未报名玩家
execute as @a[tag=pubb_participant] run attribute @s minecraft:max_health base set 20
execute as @a[tag=pubb_participant] run attribute @s minecraft:scale modifier remove rims:mushroom_scale
scoreboard players set @a[tag=pubb_participant] mushroom_expire 0
effect give @a[tag=pubb_participant] minecraft:instant_health 1 9 true
execute in pubb:arena run gamemode survival @a[tag=eliminated]
execute in minecraft:overworld run spawnpoint @a[tag=pubb_participant] -361 92 -307
tag @a remove eliminated

# 3) 回准备区
function rims:dim/evacuate
execute in minecraft:overworld run setworldspawn -361 92 -307
# 3.5) 落地之后再清空投残留（空中摘鞘翅会摔死人，所以必须放在传送之后）
tag @a[tag=pubb_participant] remove skydiving
clear @a[tag=pubb_participant] minecraft:elytra
clear @a[tag=pubb_participant] minecraft:firework_rocket
effect clear @a[tag=pubb_participant] minecraft:slow_falling
effect clear @a[tag=pubb_participant] minecraft:saturation
scoreboard players set drop_grace rims_drop 0

# 4) 状态归零
# 报名/备场阶段的计划取消：说清楚“未发车、名单保留”；普通对局中止沿用原文案
execute if score was_running rims_game matches 1 unless score #abort_silent rims_signup matches 1 if score plan_phase rims_plan matches 1..5 if score plan_game rims_plan matches 1 if score plan_mode rims_plan matches 1 run tellraw @a [{"text":"[RIMS] ","color":"gold","bold":true},{"text":"报名/备场已取消，未发车；候场名单保留。","color":"red"}]
execute if score was_running rims_game matches 1 unless score #abort_silent rims_signup matches 1 unless score plan_phase rims_plan matches 1..5 run tellraw @a {"text":"[Game] 对局已中止，已回准备区。","color":"red"}
execute if score was_running rims_game matches 1 unless score #abort_silent rims_signup matches 1 if score plan_phase rims_plan matches 1..5 if score plan_game rims_plan matches 1 if score plan_mode rims_plan matches 2 run tellraw @a {"text":"[Game] 对局已中止，已回准备区。","color":"red"}
scoreboard players set was_running rims_game 0
scoreboard players set #match_live rims_game 0
scoreboard players set state rims_game 0
function pubb:gamerule/release
function pubb:hud/release
scoreboard players set alive rims_game 0
tag @a remove alive
tag @a remove pubb_participant
