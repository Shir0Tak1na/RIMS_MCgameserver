# 管理员调试直开（ministerstart）受理：校验主世界与人数上限，备份配置并进入备场清场锁。
execute unless entity @s[type=minecraft:player] run tellraw @a {"text":"[FBO] 开发者函数请由主世界内的玩家执行。","color":"red"}
execute unless entity @s[type=minecraft:player] run scoreboard players set #req_mode fbo_tmp -1
execute unless entity @s[type=minecraft:player] run scoreboard players set plan_reject rims_plan 1
execute unless entity @s[type=minecraft:player] run return 0
execute unless dimension minecraft:overworld run tellraw @s {"text":"[FBO] 开发者函数请在主世界执行。","color":"red"}
execute unless dimension minecraft:overworld run scoreboard players set #req_mode fbo_tmp -1
execute unless dimension minecraft:overworld run scoreboard players set plan_reject rims_plan 1
execute unless dimension minecraft:overworld run return 0
# 统一报名身份：只能带 FBO 的报名标签，或完全未报名；已报名其他玩法时不抢占。
execute if entity @s[tag=rims_signup_pending] unless score @s rims_signup_game matches 5 run tellraw @s {"text":"[FBO] 你已报名其他玩法，请先退出后再使用调试发车。","color":"red"}
execute if entity @s[tag=rims_signup_pending] unless score @s rims_signup_game matches 5 run scoreboard players set #req_mode fbo_tmp -1
execute if entity @s[tag=rims_signup_pending] unless score @s rims_signup_game matches 5 run scoreboard players set plan_reject rims_plan 1
execute if entity @s[tag=rims_signup_pending] unless score @s rims_signup_game matches 5 run return 0
execute store result score #pending fbo_tmp run execute if entity @a[tag=rims_signup_pending,scores={rims_signup_game=5}]
execute unless entity @s[tag=rims_signup_pending] if score #pending fbo_tmp >= max_players fbo_cfg run tellraw @s {"text":"[FBO] 候场人数已满。","color":"red"}
execute unless entity @s[tag=rims_signup_pending] if score #pending fbo_tmp >= max_players fbo_cfg run scoreboard players set #req_mode fbo_tmp -1
execute unless entity @s[tag=rims_signup_pending] if score #pending fbo_tmp >= max_players fbo_cfg run scoreboard players set plan_reject rims_plan 1
execute unless entity @s[tag=rims_signup_pending] if score #pending fbo_tmp >= max_players fbo_cfg run return 0
execute if score #req_mode fbo_tmp matches 0..2 run scoreboard players operation mode fbo_cfg = #req_mode fbo_tmp
scoreboard players set #req_mode fbo_tmp -1
scoreboard players add @s fbo_wins 0
execute unless entity @s[tag=rims_signup_pending] run scoreboard players set @s rims_signup_game 5
execute unless entity @s[tag=rims_signup_pending] run tag @s add rims_signup_pending
scoreboard players operation @s rims_signup_seen = #clock rims_signup
# 登记调试发起者（调用者）。候场名单直接复用统一报名 pending 标签。
tag @a remove fbo_debug_admin
tag @s add fbo_debug_admin
scoreboard players set #debug fbo_tmp 1
# 备份原 min_players / top_duration，供发车或取消后原样恢复
scoreboard players operation #dev_min_backup fbo_tmp = min_players fbo_cfg
scoreboard players operation #dev_top_backup fbo_tmp = top_duration fbo_cfg
scoreboard players set #dev_cfg_saved fbo_tmp 1
scoreboard players set min_players fbo_cfg 1
scoreboard players set top_duration fbo_cfg 20
scoreboard players set #wipe_done fbo_tmp 0
scoreboard players set #state fbo_state 3
tellraw @s [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"管理员调试发车：正在清理竞技场；to_death 固定 10 秒后调用者获胜，to_top 固定 20 秒且调用者自动 1 分保持最高。","color":"yellow"}]
