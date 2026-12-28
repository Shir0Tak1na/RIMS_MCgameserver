# 受理钩子（色盲派对，由 rims:plan 调用）
# mode 1：只备场并开启报名，不检查当前在线人数；mode 2（含 start/test）：保留原人数门槛与全员入列
execute if score plan_mode rims_plan matches 1 run function colorparty:plan/admit_signup
execute if score plan_mode rims_plan matches 1 run return 0
scoreboard players set #n cp_tmp 0
# 与 PUBB / 战桥一致：只算生存 / 冒险；创造与旁观是观众（原来会把创造管理员拉进局并清包）
execute as @a[gamemode=survival] run scoreboard players add #n cp_tmp 1
execute as @a[gamemode=adventure] run scoreboard players add #n cp_tmp 1
execute if score #n cp_tmp matches 0 run tellraw @s {"text":"[色盲派对] 没有可参赛玩家。","color":"red"}
execute if score #n cp_tmp matches 0 run scoreboard players set plan_reject rims_plan 1
execute if score plan_reject rims_plan matches 1 run return 0
# 同 bridge：测试标记可能没有分数，用 unless 判断；门槛读取 cp_cfg min_players
execute if score #n cp_tmp < min_players cp_cfg unless score #test cp_tmp matches 1 run tellraw @s [{"text":"[色盲派对] 至少需要 ","color":"red"},{"score":{"name":"min_players","objective":"cp_cfg"}},{"text":" 名玩家；单人测试用 colorparty:start/test。","color":"red"}]
execute if score #n cp_tmp < min_players cp_cfg unless score #test cp_tmp matches 1 run scoreboard players set plan_reject rims_plan 1
execute if score plan_reject rims_plan matches 1 run return 0
function colorparty:game/prepare
