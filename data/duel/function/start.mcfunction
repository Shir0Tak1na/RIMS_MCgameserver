# 管理员命令：打开 Duel 单挑种类选择面板。
function duel:load
execute if score #state duel_state matches 1 run tellraw @s [{"text":"[Duel] ","color":"gold","bold":true},{"text":"报名已在进行中，剩余 ","color":"yellow"},{"score":{"name":"#signup","objective":"duel_tmp"},"color":"aqua"},{"text":" 秒。可用 /function duel:stop 取消。","color":"yellow"}]
execute if score #state duel_state matches 1 run return 0
execute if score #state duel_state matches 2..4 run tellraw @s {"text":"[Duel] 当前已有一场单挑进行中，可用 /function duel:stop 中止。","color":"red"}
execute if score #state duel_state matches 2..4 run return 0
execute if score plan_phase rims_plan matches 1..5 run tellraw @s [{"text":"[RIMS] 已有一场开场计划在进行（玩法 ","color":"red"},{"score":{"name":"plan_game","objective":"rims_plan"}},{"text":"）。先等它结束，或用占用中那个玩法的 stop 命令中止。","color":"red"}]
execute if score plan_phase rims_plan matches 1..5 run return 0
scoreboard players set req_game rims_plan 7
scoreboard players set req_force rims_plan 0
function rims:plan/taken
execute if score #busy rims_plan matches 1 run tellraw @s [{"text":"[RIMS] 已有对局或开场在进行（玩法 ","color":"red"},{"score":{"name":"#busy_id","objective":"rims_plan"}},{"text":"）。先结束它（用那个玩法的 stop 命令），再开这一局。","color":"red"}]
execute if score #busy rims_plan matches 1 run return 0
tellraw @a [{"text":"══════════ ","color":"dark_gray"},{"text":"Duel 单挑模式选择","color":"gold","bold":true},{"text":" ══════════","color":"dark_gray"}]
tellraw @a [{"text":"点击一种模式开启 60 秒 1v1 报名（点击者自动报名正常单挑位；其他玩家可用 /function duel:join 选择正常单挑或观战位；满 2 名正常单挑自动开打）：","color":"gray"}]
tellraw @a [{"text":"[Classic 经典] ","color":"aqua","bold":true,"click_event":{"action":"run_command","command":"/function duel:start/classic"},"hover_event":{"action":"show_text","value":"铁套 + 剑盾斧 + 牛排，纯近战博弈"}},{"text":"[Sumo 相扑] ","color":"yellow","bold":true,"click_event":{"action":"run_command","command":"/function duel:start/sumo"},"hover_event":{"action":"show_text","value":"悬浮小台空手互推，击落虚空判胜"}},{"text":"[BuildUHC] ","color":"gold","bold":true,"click_event":{"action":"run_command","command":"/function duel:start/builduhc"},"hover_event":{"action":"show_text","value":"钻套 + 剑斧镐 + 弓箭 + 金苹果 + 方块/水岩浆"}},{"text":"[Archer 弓箭] ","color":"green","bold":true,"click_event":{"action":"run_command","command":"/function duel:start/archer"},"hover_event":{"action":"show_text","value":"弓箭对决"}},{"text":"[Crossbow 连弩]","color":"light_purple","bold":true,"click_event":{"action":"run_command","command":"/function duel:start/crossbow"},"hover_event":{"action":"show_text","value":"PUBB 诸葛连弩 + 红蓝皮套 + 筑墙砖 + 珍珠 + 定时升级补给（10 分钟强制平局）"}}]
tellraw @a [{"text":"[Duel] ","color":"gold","bold":true},{"text":"赛前可在主世界点击 ","color":"gray"},{"text":"[自定义物品栏]","color":"light_purple","bold":true,"click_event":{"action":"run_command","command":"/trigger rims_layout_cmd set 1"},"hover_event":{"action":"show_text","value":"在主世界自定义 Duel / 战桥 的开局装备槽位顺序"}},{"text":" 调整各模式开局装备顺序。","color":"gray"}]
