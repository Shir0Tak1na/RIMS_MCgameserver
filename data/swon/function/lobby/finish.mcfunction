# 入场钩子（天弃之子）：报名大厅到点 / 房主立即发车 → 只把统一报名名单中 game=4 的在线玩家转为参赛者并入场。
# 先按通用规则校验人数（mode1）；mode2 立即发车也要求至少一名已报名玩家，不再把未报名者/手动进场者拉进对局。
function swon:signup/limits
function rims:signup/count
scoreboard players operation #lobby_n swon_tmp = #pending rims_signup
execute if score plan_mode rims_plan matches 1 run function rims:signup/admit_check
execute if score plan_reject rims_plan matches 1 run return 0
# 立即发车（mode2）：没有报名者则拒绝并静默取消
execute if score plan_mode rims_plan matches 2 if score #lobby_n swon_tmp matches ..0 run tellraw @a {"text":"[天弃之子] 当前没有已报名的玩家；请先 /function swon:join 报名候场，再由房主 /function swon:start 立即发车。","color":"yellow"}
execute if score plan_mode rims_plan matches 2 if score #lobby_n swon_tmp matches ..0 run scoreboard players set plan_reject rims_plan 1
execute if score plan_mode rims_plan matches 2 if score #lobby_n swon_tmp matches ..0 run scoreboard players set #abort_silent rims_signup 1
execute if score plan_reject rims_plan matches 1 run return 0
# 清理对局外残留的参赛身份，确保本局只有本轮通用报名者成为参赛者
tag @a remove swon_participant
# 通用 pending(game=4) → swon_participant，并摘掉报名标记
execute as @a[tag=rims_signup_pending,scores={rims_signup_game=4}] run function swon:plan/admit_player
execute if score plan_mode rims_plan matches 1 run tellraw @a [{"text":"[天弃之子] 倒计时结束，发车（","color":"green"},{"score":{"name":"#lobby_n","objective":"swon_tmp"},"color":"aqua"},{"text":" 人）。","color":"green"}]
execute if score plan_mode rims_plan matches 2 run tellraw @a [{"text":"[天弃之子] 立即发车（","color":"green"},{"score":{"name":"#lobby_n","objective":"swon_tmp"},"color":"aqua"},{"text":" 人）。","color":"green"}]
scoreboard players set #state swon_state 0
function swon:dim/enter
execute in swon:arena run function swon:game/start
# 若 game/start 因人数/入场传送失败或互斥提前返回，确保释放已申请的 swon 侧栏与 bossbar，避免空闲霸屏。
execute if score #state swon_state matches 0 run function swon:ui/cleanup
