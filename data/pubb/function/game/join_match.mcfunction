# 对局中途在 pubb:arena 内被 flow 筛出来的一名参赛者（生存 / 冒险）：补登记 + 提示
# 结算中（state 6）不再补登记，避免把结算观众写回 alive 影响名次/播报
execute if score state rims_game matches 6 run return 0
# 前提：调用方已经用 at @s if dimension pubb:arena 确认玩家就在本局维度（主世界的「欢迎加入」不算）
# 创造 / 旁观是观众：game/flow 的选择器不会把他们送进来，也不计入 #match_players
# 中途补登记的人先把自己的追溯计数清干净（他在场外挨过的打不该算进本局）
function trace:reset_one
# 清掉上一轮淘汰/死亡探针留下的状态，恢复本局的生命上限与连弩弹匣
scoreboard players set @s rims_death 0
scoreboard players set @s rims_death_last 0
attribute @s minecraft:max_health base set 50
scoreboard players set @s rims_ammo 32
scoreboard players add #match_players rims_game 1
tellraw @s {"text":"[Game] 已把你这局补登记为参赛者。","color":"aqua"}
tag @s add alive
tag @s add pubb_participant
