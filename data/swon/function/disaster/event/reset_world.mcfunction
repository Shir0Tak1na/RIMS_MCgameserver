# 一局结束的兜底清场（可重复调用）。
# 维度说明：选择器、worldborder、time 都是「按维度」算的；gamerule / weather / difficulty 是全服一份。
# 所以「按维度」的动作全部塞进 reset_world/arena，用 execute in swon:arena 调进去：
# 不管是从场地 tick 还是从主世界 /function swon:stop 进来，清的都是 swon:arena，不会顺手清主世界。
# 有本局快照才恢复全局状态，避免兜底清场覆盖其他玩法或管理员设置
execute if score #world_saved swon_tmp matches 1 if score #old_weather swon_tmp matches 0 run weather clear
execute if score #world_saved swon_tmp matches 1 if score #old_weather swon_tmp matches 1 run weather rain
execute if score #world_saved swon_tmp matches 1 if score #old_weather swon_tmp matches 2 run weather thunder
execute if score #world_saved swon_tmp matches 1 if score #old_difficulty swon_tmp matches 0 run difficulty peaceful
execute if score #world_saved swon_tmp matches 1 if score #old_difficulty swon_tmp matches 1 run difficulty easy
execute if score #world_saved swon_tmp matches 1 if score #old_difficulty swon_tmp matches 2 run difficulty normal
execute if score #world_saved swon_tmp matches 1 if score #old_difficulty swon_tmp matches 3 run difficulty hard
execute if score #world_saved swon_tmp matches 1 if score #old_natural_regen swon_tmp matches 0 run gamerule natural_health_regeneration false
execute if score #world_saved swon_tmp matches 1 if score #old_natural_regen swon_tmp matches 1 run gamerule natural_health_regeneration true
scoreboard players set #world_saved swon_tmp 0
execute in swon:arena run function swon:disaster/event/reset_world/arena
