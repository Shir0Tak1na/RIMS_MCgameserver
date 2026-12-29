# 通用大厅倒数条（rims:plan 独占刷新；玩法自己的报名钩子不再管理大厅 BossBar）
# 只负责阶段 3（倒计时）与阶段 5（等场地）；入场/取消/释放时由 rims:lobby/stop 移除
execute unless score plan_phase rims_plan matches 3..5 run return 0
scoreboard players set #20 rims_signup 20
# 进度：倒计时以 plan_ticks 为满格、plan_timer 为当前；等场地一律 0，避免越界值导致 BossBar 不更新
scoreboard players operation #lobby_max rims_signup = plan_ticks rims_plan
execute if score #lobby_max rims_signup matches ..0 run scoreboard players set #lobby_max rims_signup 1
scoreboard players set #lobby_value rims_signup 0
execute if score plan_phase rims_plan matches 3 run scoreboard players operation #lobby_value rims_signup = plan_timer rims_plan
execute if score #lobby_value rims_signup matches ..-1 run scoreboard players set #lobby_value rims_signup 0
execute if score #lobby_value rims_signup > #lobby_max rims_signup run scoreboard players operation #lobby_value rims_signup = #lobby_max rims_signup
execute store result bossbar rims:lobby max run scoreboard players get #lobby_max rims_signup
execute store result bossbar rims:lobby value run scoreboard players get #lobby_value rims_signup
# 每 tick 设置在线玩家，倒计时中途上线的玩家也能立即看到；入场/取消后同一 tick 会移除整条
bossbar set rims:lobby players @a
# 文案：报名模式 = 剩余秒数 + 当前此玩法的在线已报名人数；直开测试 = 纯倒计时；等场地 = 准备中
scoreboard players operation #lobby_sec rims_signup = plan_timer rims_plan
scoreboard players operation #lobby_sec rims_signup /= #20 rims_signup
execute if score #lobby_sec rims_signup matches ..-1 run scoreboard players set #lobby_sec rims_signup 0
# 统计时区分报名类型：role=2（目前仅 Duel 观战位）计入 #aux_pending，其余计入主报名位 #pending
execute if score plan_phase rims_plan matches 3 if score plan_mode rims_plan matches 1 run scoreboard players set #pending rims_signup 0
execute if score plan_phase rims_plan matches 3 if score plan_mode rims_plan matches 1 run scoreboard players set #aux_pending rims_signup 0
execute if score plan_phase rims_plan matches 3 if score plan_mode rims_plan matches 1 as @a[tag=rims_signup_pending] if score @s rims_signup_game = plan_game rims_plan unless score @s rims_signup_role matches 2 run scoreboard players add #pending rims_signup 1
execute if score plan_phase rims_plan matches 3 if score plan_mode rims_plan matches 1 as @a[tag=rims_signup_pending] if score @s rims_signup_game = plan_game rims_plan if score @s rims_signup_role matches 2 run scoreboard players add #aux_pending rims_signup 1
execute if score plan_phase rims_plan matches 3 if score plan_mode rims_plan matches 1 if score plan_game rims_plan matches 7 run bossbar set rims:lobby name {"text":"Duel 报名中 · 剩余 ","color":"aqua","extra":[{"score":{"name":"#lobby_sec","objective":"rims_signup"},"color":"yellow"},{"text":" 秒 · 正常单挑位 ","color":"aqua"},{"score":{"name":"#pending","objective":"rims_signup"},"color":"gold"},{"text":"/2","color":"gray"},{"text":" · 观战位 ","color":"light_purple"},{"score":{"name":"#aux_pending","objective":"rims_signup"},"color":"gold"},{"text":" 人","color":"light_purple"}]}
execute if score plan_phase rims_plan matches 3 if score plan_mode rims_plan matches 1 unless score plan_game rims_plan matches 7 run bossbar set rims:lobby name {"text":"报名中 · 剩余 ","color":"aqua","extra":[{"score":{"name":"#lobby_sec","objective":"rims_signup"},"color":"yellow"},{"text":" 秒 · 已报名 ","color":"aqua"},{"score":{"name":"#pending","objective":"rims_signup"},"color":"gold"},{"text":" 人","color":"aqua"}]}
execute if score plan_phase rims_plan matches 3 unless score plan_mode rims_plan matches 1 run bossbar set rims:lobby name {"text":"大厅等待 · 剩余 ","color":"aqua","extra":[{"score":{"name":"#lobby_sec","objective":"rims_signup"},"color":"yellow"},{"text":" 秒","color":"aqua"}]}
execute if score plan_phase rims_plan matches 5 run bossbar set rims:lobby name {"text":"场地准备中 · 请稍候…","color":"aqua","bold":true}
