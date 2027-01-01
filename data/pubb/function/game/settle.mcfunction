# 结算后归位。只认 state 6，避免中途被新开的 /function pubb:game/run 误伤
execute unless score state rims_game matches 6 run return 0
function rims:music/stop
function pubb:game/stop_zone
# 结算必须把空投链一起停掉：否则 drop/tick 会在归位后又把 state 改回 4，凭空开出一局
function pubb:drop/stop
scoreboard players set drop_grace rims_drop 0
# 仅清理本局参赛者（兼容旧存档中途升级：先归并 alive/eliminated/skydiving），绝不误清未报名玩家的鞘翅/烟花/效果/重生点/血量上限
tag @a[tag=alive] add pubb_participant
tag @a[tag=eliminated] add pubb_participant
tag @a[tag=skydiving] add pubb_participant
tag @a[tag=pubb_participant] remove skydiving
clear @a[tag=pubb_participant] minecraft:elytra
clear @a[tag=pubb_participant] minecraft:firework_rocket
effect clear @a[tag=pubb_participant] minecraft:slow_falling
effect clear @a[tag=pubb_participant] minecraft:saturation
# 解除世界边界：否则结算后还站在小圈里的人会被边界一直扣血
function pubb:zone/reset
# 比赛结束了，把旁观者放回生存并清掉标记，否则 flow 会一直把人按回旁观
execute in pubb:arena run gamemode survival @a[tag=eliminated]
# 把本局参赛者跟着走的重生点复位回准备区
execute in minecraft:overworld run spawnpoint @a[tag=pubb_participant] -361 92 -307
tag @a remove eliminated
tag @a remove alive
# 排行榜只统计本局参赛者：在清 participant 标签前保存一份用于排名的名单
tag @a[tag=pubb_participant] add pubb_ranked
# 回到准备区后把参赛者的生命上限恢复成原版 20
execute as @a[tag=pubb_participant] run attribute @s minecraft:max_health base set 20
effect give @a[tag=pubb_participant] minecraft:instant_health 1 20 true
tag @a remove pubb_participant
scoreboard players set #match_live rims_game 0
scoreboard players set state rims_game 0
function pubb:gamerule/release
function pubb:hud/release
scoreboard players set alive rims_game 0
# 回准备区之前先出本局排行榜（分数还在）
function pubb:rank/settle
tag @a remove pubb_ranked
# 回准备区结算
function rims:dim/evacuate
execute in minecraft:overworld run setworldspawn -361 92 -307
tellraw @a {"text":"[Game] 已归位。下一局： /function pubb:game/run","color":"green"}
