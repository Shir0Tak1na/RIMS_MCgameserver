# 1v1 正式开局（由 duel:plan/enter 调用；此时已满 2 名 duel_pending 且场地已建好）
function duel:trace_adapt/load
function duel:gamerule/acquire
execute as @a[tag=rims_layout_editing] at @s run function rims:layout/cancel_silent
scoreboard players set #slot_idx duel_tmp 0
tag @a[tag=duel_pending] add duel_fighter
tag @a[tag=duel_pending] remove duel_pending
tag @a[tag=duel_fighter] remove duel_p1
tag @a[tag=duel_fighter] remove duel_p2
execute as @a[tag=duel_fighter,sort=random] run function duel:game/assign_slot
execute as @a[tag=duel_fighter] run function duel:game/prepare_fighter
# 传送 A / B 两位选手进场
execute as @a[tag=duel_p1] in duel:arena run function #duel:map/spawn_a
execute as @a[tag=duel_p2] in duel:arena run function #duel:map/spawn_b
# 发放 Kit 镜像装备
execute as @a[tag=duel_fighter] run function #duel:kit/equip
# 全服公告：xx 和 xx 的 xx 对决开始了！+ 观战按钮
scoreboard players enable @a[tag=!duel_fighter] duel_spec
scoreboard players set @a duel_spec 0
tellraw @a [{"text":"[Duel] ","color":"gold","bold":true},{"selector":"@a[tag=duel_p1]","color":"aqua","bold":true},{"text":" 和 ","color":"white"},{"selector":"@a[tag=duel_p2]","color":"red","bold":true},{"text":" 的 ","color":"white"},{"nbt":"kit_name","storage":"duel:data","color":"yellow","bold":true},{"text":" 对决开始了！","color":"green","bold":true},{"text":"（地图：","color":"gray"},{"nbt":"map_name","storage":"duel:data","color":"aqua"},{"text":"） ","color":"gray"},{"text":"[点击观战]","color":"light_purple","bold":true,"click_event":{"action":"run_command","command":"/trigger duel_spec set 1"},"hover_event":{"action":"show_text","value":"点击进入 duel:arena 旁观本场对决"}}]
# 进入 3 秒（60 tick）开战冻结倒计时
scoreboard players set #countdown duel_tmp 60
scoreboard players set #elapsed duel_tmp 0
scoreboard players set #20 duel_tmp 20
scoreboard players operation #fight_limit duel_tmp = fight_sec duel_cfg
execute if score #kit_fight_sec duel_tmp matches 1.. run scoreboard players operation #fight_limit duel_tmp = #kit_fight_sec duel_tmp
scoreboard players operation #fight_limit duel_tmp *= #20 duel_tmp
scoreboard players set #state duel_state 2
