# 报名倒计时结束：校验人数 → 仅报名者入列 → 清候场标记 → 进场地维度开第一回合
function colorparty:signup/limits
function rims:signup/prune_ineligible
function rims:signup/admit_check
execute if score plan_reject rims_plan matches 1 run return 0
# 报名模式没有走 game/join_all；正式入场前仍按 cp_cfg 应用 PvP 规则。
execute if score pvp cp_cfg matches 1 run gamerule pvp true
execute if score pvp cp_cfg matches 0 run gamerule pvp false
execute as @a[tag=rims_signup_pending,scores={rims_signup_game=3}] run function colorparty:plan/admit_player
tellraw @a [{"text":"[色盲派对] ","color":"aqua"},{"text":"报名截止，共 "},{"score":{"name":"#pending","objective":"rims_signup"}},{"text":" 人入场，准备开始第一回合。","color":"aqua"}]
execute in colorparty:arena run function colorparty:round/first
