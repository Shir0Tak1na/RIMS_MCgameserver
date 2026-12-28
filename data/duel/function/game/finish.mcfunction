# BO1 结算：刷新最后一击伤害 → 标记胜负 → 播报胜者红心/伤害/回复 → 清理送回主世界
# 输入：#win_slot duel_tmp (0=平局 1=P1胜 2=P2胜)，#end_reason duel_tmp (1=击杀 2=击落虚空 3=对手断线 4=时间到)
# 先立即 flush trace，确保致命一击计入 trace_out
execute as @a[tag=duel_fighter] run function trace:flush

# 结束原因文案
data modify storage duel:data end_reason set value "对局结束"
execute if score #end_reason duel_tmp matches 1 run data modify storage duel:data end_reason set value "击杀"
execute if score #end_reason duel_tmp matches 2 run data modify storage duel:data end_reason set value "击落虚空"
execute if score #end_reason duel_tmp matches 3 run data modify storage duel:data end_reason set value "对手断线"
execute if score #end_reason duel_tmp matches 4 run data modify storage duel:data end_reason set value "时间到"

# 标记胜者/败者并读取胜者剩余血量（×10）
tag @a[tag=duel_fighter] remove duel_winner
tag @a[tag=duel_fighter] remove duel_loser
execute if score #win_slot duel_tmp matches 1 run tag @a[tag=duel_p1] add duel_winner
execute if score #win_slot duel_tmp matches 1 run tag @a[tag=duel_p2] add duel_loser
execute if score #win_slot duel_tmp matches 2 run tag @a[tag=duel_p2] add duel_winner
execute if score #win_slot duel_tmp matches 2 run tag @a[tag=duel_p1] add duel_loser
scoreboard players add @a[tag=duel_winner] duel_wins 1

# 计算胜者剩余血量与红心条（向上取整，每颗心 = 2.0 HP = 20）
scoreboard players set #w_hp duel_tmp 0
execute as @a[tag=duel_winner] store result score #w_hp duel_tmp run data get entity @s Health 10
execute if score #w_hp duel_tmp matches ..-1 run scoreboard players set #w_hp duel_tmp 0
scoreboard players set #10 duel_tmp 10
scoreboard players set #20 duel_tmp 20
scoreboard players operation #w_hp_int duel_tmp = #w_hp duel_tmp
scoreboard players operation #w_hp_int duel_tmp /= #10 duel_tmp
scoreboard players operation #w_hp_dec duel_tmp = #w_hp duel_tmp
scoreboard players operation #w_hp_dec duel_tmp %= #10 duel_tmp
scoreboard players operation #w_hearts duel_tmp = #w_hp duel_tmp
scoreboard players add #w_hearts duel_tmp 19
scoreboard players operation #w_hearts duel_tmp /= #20 duel_tmp
execute if score #w_hp duel_tmp matches 0 run scoreboard players set #w_hearts duel_tmp 0
function duel:game/build_hearts

# 全服播报结算头
tellraw @a [{"text":"[Duel] ","color":"gold","bold":true},{"text":"══════════ ","color":"dark_gray"},{"nbt":"kit_name","storage":"duel:data","color":"aqua","bold":true},{"text":" 单挑结束 ══════════","color":"dark_gray"}]
# 胜负行：胜者 ❤❤❤ (X.Y HP) ： 败者（含断线离线对手兼容）
execute if score #win_slot duel_tmp matches 1.. if entity @a[tag=duel_loser] run tellraw @a [{"text":"[Duel] ","color":"gold","bold":true},{"selector":"@a[tag=duel_winner]","color":"green","bold":true},{"text":" ","color":"white"},{"nbt":"win_hearts","storage":"duel:data","color":"red","bold":true},{"text":" (","color":"gray"},{"score":{"name":"#w_hp_int","objective":"duel_tmp"},"color":"red"},{"text":".","color":"red"},{"score":{"name":"#w_hp_dec","objective":"duel_tmp"},"color":"red"},{"text":" HP) ： ","color":"gray"},{"selector":"@a[tag=duel_loser]","color":"yellow"},{"text":"  （","color":"dark_gray"},{"nbt":"end_reason","storage":"duel:data","color":"gray"},{"text":"）","color":"dark_gray"}]
execute if score #win_slot duel_tmp matches 1.. unless entity @a[tag=duel_loser] run tellraw @a [{"text":"[Duel] ","color":"gold","bold":true},{"selector":"@a[tag=duel_winner]","color":"green","bold":true},{"text":" ","color":"white"},{"nbt":"win_hearts","storage":"duel:data","color":"red","bold":true},{"text":" (","color":"gray"},{"score":{"name":"#w_hp_int","objective":"duel_tmp"},"color":"red"},{"text":".","color":"red"},{"score":{"name":"#w_hp_dec","objective":"duel_tmp"},"color":"red"},{"text":" HP) ： ","color":"gray"},{"text":"离线对手","color":"gray"},{"text":"  （","color":"dark_gray"},{"nbt":"end_reason","storage":"duel:data","color":"gray"},{"text":"）","color":"dark_gray"}]
execute if score #win_slot duel_tmp matches 0 run tellraw @a [{"text":"[Duel] ","color":"gold","bold":true},{"text":"本场单挑平局！  （","color":"yellow"},{"nbt":"end_reason","storage":"duel:data","color":"gray"},{"text":"）","color":"yellow"}]

# 双方造成伤害与回复血量明细
execute as @a[tag=duel_p1] run function duel:game/report_player
execute as @a[tag=duel_p2] run function duel:game/report_player

# 标题提示
execute as @a[tag=duel_winner] run title @s title {"text":"VICTORY","color":"gold","bold":true}
execute as @a[tag=duel_winner] run title @s subtitle {"text":"你赢得了本次单挑！","color":"green"}
execute as @a[tag=duel_loser] run title @s title {"text":"DEFEAT","color":"red","bold":true}
execute as @a[tag=duel_loser] run title @s subtitle {"text":"再接再厉！","color":"gray"}
execute if score #win_slot duel_tmp matches 0 as @a[tag=duel_fighter] run title @s title {"text":"DRAW","color":"yellow","bold":true}

# 统一清理并送回全员（选手 + 观战者）
function duel:game/cleanup
