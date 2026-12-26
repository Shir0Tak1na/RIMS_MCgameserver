# FBO MapGen | 手动一键预览：仅空闲时可用。保留区块、分 tick 全清竞技场（含残留实体）、再抽一张整图。
# 对局/报名/备场清场或 RIMS 其他玩法运行期间不会清场。此函数不改变地图编号配置，也不启动对局。
function fbo:load
execute if score #state fbo_state matches 1..3 run tellraw @a [{"text":"[FBO MapGen] ","color":"light_purple","bold":true},{"text":"对局、报名或备场进行中，不能在此时重建预览场地。","color":"red"}]
execute if score #state fbo_state matches 1..3 run return 0
execute if score plan_phase rims_plan matches 1..5 run tellraw @a [{"text":"[RIMS] 已有一场开场计划在进行（玩法 ","color":"red"},{"score":{"name":"plan_game","objective":"rims_plan"}},{"text":"）。先等它结束，或用占用中那个玩法的 stop 命令中止。","color":"red"}]
execute if score plan_phase rims_plan matches 1..5 run return 0
scoreboard players set req_game rims_plan 5
scoreboard players set req_force rims_plan 0
function rims:plan/taken
execute if score #busy rims_plan matches 1 run tellraw @a [{"text":"[RIMS] 已有对局或开场在进行（玩法 ","color":"red"},{"score":{"name":"#busy_id","objective":"rims_plan"}},{"text":"）。先结束它（用那个玩法的 stop 命令），再预览场地。","color":"red"}]
execute if score #busy rims_plan matches 1 run return 0
scoreboard players set #state fbo_state 3
scoreboard players set #wipe_mode fbo_tmp 2
tellraw @a [{"text":"[FBO MapGen] ","color":"light_purple","bold":true},{"text":"正在分 tick 清理竞技场并生成预览场地...","color":"gray"}]
function fbo:arena/wipe_start
