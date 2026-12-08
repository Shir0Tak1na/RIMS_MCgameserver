# 中止对局：停掉所有异步链 → 清场 → 把人送回准备区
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
scoreboard players set mg_autostart mapgen 0
scoreboard players set drop_wait rims_drop -1
bossbar set phase_barwait visible false

# 2) 清场：物资箱、空投、安全区与边界、区域内的实体
function rims:reset/area
# 清场时地图必须还加载着，loot/clear 才能清掉室内点位；清完再卸 forceload
forceload remove -239 -239 0 0

# 2.5) 恢复生命上限与被淘汰玩家的状态
execute as @a run attribute @s minecraft:max_health base set 20
effect give @a minecraft:instant_health 1 9 true
gamemode survival @a[tag=eliminated]
spawnpoint @a -361 92 -307
tag @a remove eliminated

# 3) 回准备区
function rims:lobby/tp
setworldspawn -361 92 -307

# 4) 状态归零
execute if score was_running rims_game matches 1 run tellraw @a {"text":"[Game] 对局已中止，已回准备区。","color":"red"}
scoreboard players set was_running rims_game 0
scoreboard players set #match_live rims_game 0
scoreboard players set state rims_game 0
gamerule keep_inventory false
scoreboard players set alive rims_game 0
tag @a remove alive
