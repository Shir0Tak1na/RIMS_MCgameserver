# 倒计时结束时的通用人数校验：达标返回（保持 plan_reject=0），不达标设置 reject + 静默标记
function rims:signup/count
execute if score #pending rims_signup < #min rims_signup run tellraw @a [{"text":"[RIMS] ","color":"gold","bold":true},{"text":"报名结束：当前 ","color":"yellow"},{"score":{"name":"#pending","objective":"rims_signup"},"color":"gold"},{"text":" 人报名，至少需要 ","color":"yellow"},{"score":{"name":"#min","objective":"rims_signup"},"color":"yellow"},{"text":" 人。本次未发车，候场名单保留；可继续加入候场，等待下次开启。","color":"red"}]
execute if score #pending rims_signup < #min rims_signup run scoreboard players set plan_reject rims_plan 1
execute if score #pending rims_signup < #min rims_signup run scoreboard players set #abort_silent rims_signup 1
execute if score plan_reject rims_plan matches 1 run return 0
execute if score #pending rims_signup > #max rims_signup run tellraw @a [{"text":"[RIMS] ","color":"gold","bold":true},{"text":"报名结束：当前 ","color":"yellow"},{"score":{"name":"#pending","objective":"rims_signup"},"color":"gold"},{"text":" 人报名，超过上限 ","color":"yellow"},{"score":{"name":"#max","objective":"rims_signup"},"color":"yellow"},{"text":" 人。本次未发车，候场名单保留。","color":"red"}]
execute if score #pending rims_signup > #max rims_signup run scoreboard players set plan_reject rims_plan 1
execute if score #pending rims_signup > #max rims_signup run scoreboard players set #abort_silent rims_signup 1
execute if score plan_reject rims_plan matches 1 run return 0
tellraw @a [{"text":"[RIMS] ","color":"gold","bold":true},{"text":"报名结束：共 ","color":"green"},{"score":{"name":"#pending","objective":"rims_signup"},"color":"green"},{"text":" 人，达到发车人数，准备入场！","color":"green"}]
