# 查询 Duel 状态（只读）
function duel:load
execute store result score #pending duel_tmp run execute if entity @a[tag=duel_pending]
execute store result score #specs duel_tmp run execute if entity @a[tag=duel_spec]
tellraw @s [{"text":"[Duel] ","color":"gold","bold":true},{"text":"单挑状态","color":"white"}]
execute if score #state duel_state matches 0 run tellraw @s {"text":"状态：空闲","color":"green"}
execute if score #state duel_state matches 1 run tellraw @s [{"text":"状态：报名中  种类：","color":"yellow"},{"nbt":"kit_name","storage":"duel:data","color":"aqua"},{"text":"  已报：","color":"gray"},{"score":{"name":"#pending","objective":"duel_tmp"},"color":"gold"},{"text":"/2  剩余：","color":"gray"},{"score":{"name":"#signup","objective":"duel_tmp"},"color":"aqua"},{"text":" 秒","color":"gray"}]
execute if score #state duel_state matches 2 run tellraw @s [{"text":"状态：开战倒计时  种类：","color":"gold"},{"nbt":"kit_name","storage":"duel:data","color":"aqua"},{"text":"  观战：","color":"gray"},{"score":{"name":"#specs","objective":"duel_tmp"},"color":"yellow"},{"text":" 人","color":"gray"}]
execute if score #state duel_state matches 3 run tellraw @s [{"text":"状态：对决进行中  种类：","color":"gold"},{"nbt":"kit_name","storage":"duel:data","color":"aqua"},{"text":"  观战：","color":"gray"},{"score":{"name":"#specs","objective":"duel_tmp"},"color":"yellow"},{"text":" 人","color":"gray"}]
