# 秒数换算 + 进度条（阶段/剩余/存活放条上）+ 侧栏灾害列表
scoreboard players set #20 swon_tmp 20
scoreboard players operation #bar_value swon_tmp = #timer swon_timer
execute if score #state swon_state matches 6 run scoreboard players operation #bar_value swon_tmp = #lobby_timer swon_tmp
execute if score #bar_value swon_tmp matches ..-1 run scoreboard players set #bar_value swon_tmp 0
scoreboard players operation #sec swon_tmp = #bar_value swon_tmp
scoreboard players operation #sec swon_tmp /= #20 swon_tmp
# 进度条上限：报名 6 / 转场 1 / 灾害 2 / 终局等待 3 / deathmatch 4
scoreboard players set #bar_max swon_tmp 200
execute if score #state swon_state matches 1 run scoreboard players operation #bar_max swon_tmp = cfg_transition swon_cfg
execute if score #state swon_state matches 1 run scoreboard players operation #bar_max swon_tmp *= #20 swon_tmp
execute if score #state swon_state matches 2 run scoreboard players operation #bar_max swon_tmp = cfg_stage swon_cfg
execute if score #state swon_state matches 2 run scoreboard players operation #bar_max swon_tmp *= #20 swon_tmp
execute if score #state swon_state matches 3 run scoreboard players set #bar_max swon_tmp 3600
execute if score #state swon_state matches 4 run scoreboard players set #bar_max swon_tmp 1200
execute if score #state swon_state matches 6 run scoreboard players operation #bar_max swon_tmp = cfg_lobby swon_cfg
execute if score #state swon_state matches 6 run scoreboard players operation #bar_max swon_tmp *= #20 swon_tmp
execute if score #bar_max swon_tmp matches ..0 run scoreboard players set #bar_max swon_tmp 1
execute store result bossbar swon:phase max run scoreboard players get #bar_max swon_tmp
execute store result bossbar swon:phase value run scoreboard players get #bar_value swon_tmp
bossbar set swon:phase players @a
bossbar set swon:phase visible true
# 条标题按状态分（text+extra 对象写法，与 bridge 的 bossbar 一致）
execute if score #state swon_state matches 6 if score #map_ready swon_map matches 1 run bossbar set swon:phase name {"text":"报名中 · 剩余 ","color":"aqua","extra":[{"score":{"name":"#sec","objective":"swon_tmp"}},{"text":" 秒 · 已报名 ","color":"gray"},{"score":{"name":"#lobby_n","objective":"swon_tmp"}},{"text":" 人","color":"gray"}]}
execute if score #state swon_state matches 6 if score #map_ready swon_map matches 0 run bossbar set swon:phase name {"text":"报名中 · 剩余 ","color":"yellow","extra":[{"score":{"name":"#sec","objective":"swon_tmp"}},{"text":" 秒 · 已报名 ","color":"gray"},{"score":{"name":"#lobby_n","objective":"swon_tmp"}},{"text":" 人 · 场地图生成中","color":"gray"}]}
execute if score #state swon_state matches 1 if score #prepare_wait swon_tmp matches 1 run bossbar set swon:phase name {"text":"开场预备 · 等待玩家落地","color":"yellow","extra":[{"text":" · 存活 ","color":"gray"},{"score":{"name":"#alive","objective":"swon_tmp"}},{"text":" 人","color":"gray"}]}
execute if score #state swon_state matches 1 unless score #prepare_wait swon_tmp matches 1 run bossbar set swon:phase name {"text":"第 ","color":"aqua","extra":[{"score":{"name":"#phase","objective":"swon_phase"}},{"text":" 阶段 · 转场 ","color":"aqua"},{"score":{"name":"#sec","objective":"swon_tmp"}},{"text":" 秒后开始 · 存活 ","color":"gray"},{"score":{"name":"#alive","objective":"swon_tmp"}},{"text":" 人","color":"gray"}]}
execute if score #state swon_state matches 2 run bossbar set swon:phase name {"text":"第 ","color":"red","extra":[{"score":{"name":"#phase","objective":"swon_phase"}},{"text":" 阶段 · 灾害时段 剩余 ","color":"red"},{"score":{"name":"#sec","objective":"swon_tmp"}},{"text":" 秒 · 存活 ","color":"gray"},{"score":{"name":"#alive","objective":"swon_tmp"}},{"text":" 人","color":"gray"}]}
execute if score #state swon_state matches 3 run bossbar set swon:phase name {"text":"终局等待 · 剩余 ","color":"gold","extra":[{"score":{"name":"#sec","objective":"swon_tmp"}},{"text":" 秒 · 存活 ","color":"gray"},{"score":{"name":"#alive","objective":"swon_tmp"}},{"text":" 人","color":"gray"}]}
execute if score #state swon_state matches 4 run bossbar set swon:phase name {"text":"DEATHMATCH · 剩余 ","color":"dark_red","bold":true,"extra":[{"score":{"name":"#sec","objective":"swon_tmp"}},{"text":" 秒 · 存活 ","color":"gray"},{"score":{"name":"#alive","objective":"swon_tmp"}},{"text":" 人","color":"gray"}]}
# 侧栏：先清上一轮条目，再按当前 active 列表重建（若所有权栈意外丢失则补申）
execute if score #state swon_state matches 1..6 unless data storage rims:ui stack[{owner:"swon"}] run function swon:ui/acquire_sidebar
function swon:ui/hud_reset
function swon:ui/hud_fill
scoreboard players reset 无灾害 swon_hud
execute unless data storage swon:runtime active[0] run scoreboard players set 无灾害 swon_hud 1
# 持续灾害每 40 tick 轮换一项；直接伤害灾害由受击入口即时提示
execute if score #state swon_state matches 1..4 run function swon:ui/actionbar_tick
