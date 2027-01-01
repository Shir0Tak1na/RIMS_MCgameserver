# Duel 统一报名入口（/function duel:join、统一报名公告的 [点击报名]、旧 duel_join trigger 都到这里）：
# 先选报名模式，点击模式按钮即自动写入 rims:signup 统一报名名单（正常单挑位=主报名位，观战位=辅助报名位）。
function duel:load
execute unless entity @s[type=minecraft:player] run return 0
execute unless dimension minecraft:overworld run tellraw @s {"text":"[Duel] 请在主世界报名/选择模式。","color":"red"}
execute unless dimension minecraft:overworld run return 0
execute if score #state duel_state matches 2..4 run tellraw @s {"text":"[Duel] 对局进行中，等本局结束后再报名。","color":"red"}
execute if score #state duel_state matches 2..4 run return 0
execute if score plan_phase rims_plan matches 1..5 unless score plan_game rims_plan matches 7 run tellraw @s {"text":"[RIMS] 另一场对局正在备场或报名，请稍后再试。","color":"red"}
execute if score plan_phase rims_plan matches 1..5 unless score plan_game rims_plan matches 7 run return 0
function duel:signup/limits
function rims:signup/count
tellraw @s [{"text":"══════════ ","color":"dark_gray"},{"text":"Duel 报名 · 选择模式","color":"gold","bold":true},{"text":" ══════════","color":"dark_gray"}]
tellraw @s [{"text":"当前正常单挑位 ","color":"gray"},{"score":{"name":"#pending","objective":"rims_signup"},"color":"aqua"},{"text":"/2 人 · 观战位 ","color":"gray"},{"score":{"name":"#aux_pending","objective":"rims_signup"},"color":"light_purple"},{"text":" 人","color":"gray"}]
tellraw @s [{"text":"[正常单挑] ","color":"aqua","bold":true,"click_event":{"action":"run_command","command":"/function duel:join/duel"},"hover_event":{"action":"show_text","value":"报名正常单挑位：最多 2 人，满 2 人自动开打（点击即自动报名）"}},{"text":"  ","color":"gray"},{"text":"[观战位] ","color":"light_purple","bold":true,"click_event":{"action":"run_command","command":"/function duel:join/spectate"},"hover_event":{"action":"show_text","value":"报名观战位：开赛时以旁观模式与选手一同进入 Duel 维度（点击即自动报名）"}}]
tellraw @s [{"text":"点击一种模式即自动报名；之后可点 ","color":"gray"},{"text":"[退出报名/候场]","color":"red","bold":true,"click_event":{"action":"run_command","command":"/function duel:leave"},"hover_event":{"action":"show_text","value":"退出 Duel 报名候场"}},{"text":" 取消。","color":"gray"}]
