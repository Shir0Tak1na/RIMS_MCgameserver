# 结算后归位。只认 state 6，避免中途被新开的 /function rims:game/run 误伤
execute unless score state rims_game matches 6 run return 0
function rims:game/stop_zone
# 解除世界边界：否则结算后还站在小圈里的人会被边界一直扣血
function zonez:zreset
# 比赛结束了，把旁观者放回生存并清掉标记，否则 flow 会一直把人按回旁观
gamemode survival @a[tag=eliminated]
# 把比赛期间跟着玩家走的重生点复位回准备区（所有人）
spawnpoint @a -361 92 -307
tag @a remove eliminated
tag @a remove alive
# 回到准备区后把生命上限恢复成原版 20
execute as @a run attribute @s minecraft:max_health base set 20
effect give @a minecraft:instant_health 1 20 true
scoreboard players set #match_live rims_game 0
scoreboard players set state rims_game 0
gamerule keep_inventory false
scoreboard players set alive rims_game 0
# 回准备区结算
function rims:lobby/tp
setworldspawn -361 92 -307
tellraw @a {"text":"[Game] 已归位。下一局： /function rims:game/run","color":"green"}
