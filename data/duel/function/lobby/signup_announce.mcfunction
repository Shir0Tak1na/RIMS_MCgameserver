# 报名倒计时广播
execute store result score #pending duel_tmp run execute if entity @a[tag=duel_pending]
tellraw @a [{"text":"[Duel] ","color":"gold","bold":true},{"nbt":"kit_name","storage":"duel:data","color":"aqua"},{"text":" 报名剩余 ","color":"gray"},{"score":{"name":"#signup","objective":"duel_tmp"},"color":"yellow"},{"text":" 秒（","color":"gray"},{"score":{"name":"#pending","objective":"duel_tmp"},"color":"gold"},{"text":"/2） ","color":"gray"},{"text":"[点击报名]","color":"green","bold":true,"click_event":{"action":"run_command","command":"/trigger duel_join set 1"}}]
