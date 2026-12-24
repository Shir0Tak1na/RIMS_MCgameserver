# 管理员调试发车：自动把调用者加入候场并跳过 min_players 门槛；原人数门槛和 top_duration 在发车后恢复。
# 调试规则：to_death 固定 10 秒（200 tick）后调用者获胜；to_top 固定 20 秒（400 tick），
# 调用者开局自动 1 分且只有调用者可以得分，保证调用者以最高分获胜。正常 fbo:start 不受影响。
function fbo:load
execute if score #state fbo_state matches 1 run tellraw @s {"text":"[FBO] 已有一局在进行中。","color":"red"}
execute if score #state fbo_state matches 1 run return 0
execute if score #state fbo_state matches 2 run tellraw @s {"text":"[FBO] 报名进行中，请等待发车或先用 /function fbo:stop 取消报名。","color":"red"}
execute if score #state fbo_state matches 2 run return 0
# 开发者同样需要在主世界，才能记录正确的入场前坐标并自动加入候场。
execute unless dimension minecraft:overworld run tellraw @s {"text":"[FBO] 开发者函数请在主世界执行。","color":"red"}
execute unless dimension minecraft:overworld run return 0
execute store result score #pending fbo_tmp run execute if entity @a[tag=fbo_pending]
# 调用者尚未候场时自动加入候场；若候场已满则拒绝，不挤掉原有候场玩家。
execute unless entity @s[tag=fbo_pending] if score #pending fbo_tmp >= max_players fbo_cfg run tellraw @s {"text":"[FBO] 候场人数已满。","color":"red"}
execute unless entity @s[tag=fbo_pending] if score #pending fbo_tmp >= max_players fbo_cfg run return 0
scoreboard players add @s fbo_wins 0
execute unless entity @s[tag=fbo_pending] run tag @s add fbo_pending
# 登记调试发起者（调用者）：mode/start_top 据此加分，give_point 据此屏蔽其他人的得分，结算据此判定调用者获胜。
tag @a remove fbo_debug_admin
tag @s add fbo_debug_admin
scoreboard players set #debug fbo_tmp 1
# 暂存原 min_players 和 top_duration，临时设门槛 1、to_top 限时 20 秒供 game/start 快照；返回后原样恢复。
scoreboard players operation #dev_min_backup fbo_tmp = min_players fbo_cfg
scoreboard players operation #dev_top_backup fbo_tmp = top_duration fbo_cfg
scoreboard players set min_players fbo_cfg 1
scoreboard players set top_duration fbo_cfg 20
tellraw @s [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"管理员调试发车：跳过人数门槛；to_death 固定 10 秒后调用者获胜，to_top 固定 20 秒且调用者自动 1 分保持最高。","color":"yellow"}]
function fbo:game/start
scoreboard players operation min_players fbo_cfg = #dev_min_backup fbo_tmp
scoreboard players operation top_duration fbo_cfg = #dev_top_backup fbo_tmp
# 发车失败则回滚调试标记，避免污染之后正常对局。
execute unless score #state fbo_state matches 1 run tag @s remove fbo_debug_admin
execute unless score #state fbo_state matches 1 run scoreboard players set #debug fbo_tmp 0
