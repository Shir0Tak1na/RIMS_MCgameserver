# 查看天坑运行状态、在线参赛人数与已运行秒数。
function pit:load
execute unless score #state pit_state matches 1 run tellraw @a {"text":"[天坑] 当前空闲，可用 /function pit:join 开启对局。","color":"gray"}
execute unless score #state pit_state matches 1 run return 0
execute store result score #pit_players pit_tmp run execute if entity @a[tag=pit_player]
scoreboard players operation #pit_secs pit_tmp = #uptime pit_tmp
scoreboard players set #pit_twenty pit_tmp 20
scoreboard players operation #pit_secs pit_tmp /= #pit_twenty pit_tmp
tellraw @a [{"text":"[天坑] ","color":"gold","bold":true},{"text":"运行中 · 坑内 ","color":"green"},{"score":{"name":"#pit_players","objective":"pit_tmp"}},{"text":" 人 · 已运行 ","color":"gray"},{"score":{"name":"#pit_secs","objective":"pit_tmp"}},{"text":" 秒","color":"gray"}]
