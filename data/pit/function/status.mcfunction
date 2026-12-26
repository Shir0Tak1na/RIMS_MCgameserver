# 查看天坑运行状态、在线参赛人数与已运行秒数。
function pit:load
function pit:signup/limits
execute unless score #state pit_state matches 1 run tellraw @a {"text":"[天坑] 当前空闲/报名中；管理员用 /function pit:start 开启报名，玩家用 /function pit:join 加入候场或报名。","color":"gray"}
execute unless score #state pit_state matches 1 run function rims:signup/status
execute unless score #state pit_state matches 1 run function rims:plan/status
execute unless score #state pit_state matches 1 run return 0
execute store result score #pit_players pit_tmp run execute if entity @a[tag=pit_player]
scoreboard players operation #pit_secs pit_tmp = #uptime pit_tmp
scoreboard players set #pit_twenty pit_tmp 20
scoreboard players operation #pit_secs pit_tmp /= #pit_twenty pit_tmp
tellraw @a [{"text":"[天坑] ","color":"gold","bold":true},{"text":"运行中 · 坑内 ","color":"green"},{"score":{"name":"#pit_players","objective":"pit_tmp"}},{"text":" 人 · 已运行 ","color":"gray"},{"score":{"name":"#pit_secs","objective":"pit_tmp"}},{"text":" 秒","color":"gray"}]
