# 单人局挑战结束：不再依赖调用方 as 谁，名字用选择器取，避免选择器为空时整句不执行
execute if score #state swon_state matches 0 run return 0
scoreboard players operation #solo_minutes swon_tmp = #solo_elapsed swon_tmp
scoreboard players operation #solo_minutes swon_tmp /= #60 swon_tmp
scoreboard players operation #solo_seconds swon_tmp = #solo_elapsed swon_tmp
scoreboard players operation #solo_seconds swon_tmp %= #60 swon_tmp
scoreboard players set #state swon_state 5
tellraw @a [{"selector":"@a[tag=swon_participant,limit=1]","color":"gold"},{"text":" 挑战结束 · 存活时间 ","color":"yellow"},{"score":{"name":"#solo_minutes","objective":"swon_tmp"}},{"text":" 分 "},{"score":{"name":"#solo_seconds","objective":"swon_tmp"}},{"text":" 秒","color":"yellow"}]
function swon:disaster/cleanup_all
function swon:game/finish
