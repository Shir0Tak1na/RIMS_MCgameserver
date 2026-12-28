# 报名倒计时结束：校验人数 → 只给报名者分候选/队伍 → 清包进大厅 → 清候场标记 → 正式入场
function bridge:signup/limits
function rims:signup/prune_ineligible
function rims:signup/admit_check
execute if score plan_reject rims_plan matches 1 run return 0
scoreboard players operation #n br_tmp = #pending rims_signup
tag @a remove br_candidate
execute as @a[tag=rims_signup_pending,scores={rims_signup_game=2}] run tag @s add br_candidate
function bridge:game/split
tellraw @a [{"text":"[战桥] 报名截止，分队完成：红 ","color":"gold"},{"score":{"name":"#r","objective":"br_tmp"}},{"text":" 人 / 蓝 ","color":"gold"},{"score":{"name":"#b","objective":"br_tmp"}},{"text":" 人。","color":"gold"}]
function bridge:plan/lobby
execute as @a[tag=rims_signup_pending,scores={rims_signup_game=2}] run function rims:signup/consume
function bridge:game/go
