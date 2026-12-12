# 中止对局：停掉所有异步链 → 清场 → 把人送回准备区
execute if score state br_state matches 1.. run tellraw @a {"text":"[RIMS] 小游戏进行中，先结束小游戏。","color":"red"}
execute if score state br_state matches 1.. run return 0
execute if score state cp_state matches 1.. run tellraw @a {"text":"[RIMS] 小游戏进行中，先结束小游戏。","color":"red"}
execute if score state cp_state matches 1.. run return 0
execute if score state rims_game matches 1..7 run scoreboard players set was_running rims_game 1

# 1) 停掉所有可能还在排队的异步链（建图后半段、物资、空投、计时）
schedule clear rims:mapgen/step
schedule clear rims:mapgen/retry
schedule clear rims:mapgen/clear_step
schedule clear rims:mapgen/fill_under2
schedule clear rims:mapgen/fill_under3
schedule clear rims:mapgen/carve
schedule clear rims:mapgen/done
schedule clear rims:mapgen/fill_under4
schedule clear rims:game/settle
schedule clear rims:game/lobby_tick
schedule clear rims:drop/launch
schedule clear opencase:loot/summon_point
schedule clear opencase:loot/place_all
schedule clear opencase:loot/settle
schedule clear opencase:loot/ensure
schedule clear opencase:loot/glow_end
schedule clear opencase:loot/scan_tick
schedule clear opencase:awarenotice
schedule clear opencase:carepackagedrop
schedule clear opencase:carepackage_ensure
schedule clear opencase:carepackage_glow
schedule clear opencase:carepackage_glow_end
schedule clear zonez:zphasepre
schedule clear zonez:zphase0
schedule clear zonez:zphase1
schedule clear zonez:zphase2
schedule clear zonez:zphase3
schedule clear zonez:zphase4
schedule clear zonez:zphaseend
schedule clear zonez:zphasefinal
schedule clear zonez:zdeathmatch_wait
schedule clear zonez:zdeathmatch_shrink
schedule clear rims:final_drop
schedule clear rims:final_tick
schedule clear rims:final_lava_step
kill @e[type=minecraft:text_display,tag=rims_dmg]
scoreboard players set #bomb_state safe_zone 0
scoreboard players set mg_autostart mapgen 0
scoreboard players set drop_wait rims_drop -1
bossbar set phase_barwait visible false

# 2) 清场：物资箱、空投、安全区与边界、区域内的实体
function rims:reset/area
# 清场时地图必须还加载着，loot/clear 才能清掉室内点位；清完再卸 forceload
forceload remove -239 -239 0 0
# 作废本轮建图的完成令牌：即便有漏网的 mapgen/done 被排上，也不会再宣布地图可用
scoreboard objectives add mapgen dummy "MapGen"
scoreboard players add mg_gen mapgen 1

# 2.5) 恢复生命上限与被淘汰玩家的状态
execute as @a run attribute @s minecraft:max_health base set 20
execute as @a run attribute @s minecraft:scale modifier remove rims:mushroom_scale
scoreboard players set @a mushroom_expire 0
effect give @a minecraft:instant_health 1 9 true
gamemode survival @a[tag=eliminated]
spawnpoint @a -361 92 -307
tag @a remove eliminated

# 3) 回准备区
function rims:lobby/tp
setworldspawn -361 92 -307
# 3.5) 落地之后再清空投残留（空中摘鞘翅会摔死人，所以必须放在传送之后）
tag @a remove skydiving
clear @a minecraft:elytra
clear @a minecraft:firework_rocket
effect clear @a minecraft:slow_falling
effect clear @a minecraft:saturation
scoreboard players set drop_grace rims_drop 0

# 4) 状态归零
execute if score was_running rims_game matches 1 run tellraw @a {"text":"[Game] 对局已中止，已回准备区。","color":"red"}
scoreboard players set was_running rims_game 0
scoreboard players set #match_live rims_game 0
scoreboard players set state rims_game 0
gamerule keep_inventory false
scoreboard players set alive rims_game 0
tag @a remove alive
