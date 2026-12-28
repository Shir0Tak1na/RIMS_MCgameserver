# 管理员命令：打开模式选择菜单。点击按钮后分别调用 start/random、start/to_death 或 start/to_top，开启 60 秒报名。
function fbo:load
execute if score #state fbo_state matches 1 run tellraw @a {"text":"[FBO] 已有一局在进行中。","color":"red"}
execute if score #state fbo_state matches 1 run return 0
execute if score #state fbo_state matches 2 run tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"报名已在进行中，剩余 ","color":"yellow"},{"score":{"name":"#signup","objective":"fbo_tmp"},"color":"gold"},{"text":" 秒。请等待倒计时结束。","color":"yellow"}]
execute if score #state fbo_state matches 2 run return 0
execute if score #state fbo_state matches 3 run tellraw @s {"text":"[FBO] 竞技场正在清理备场中，请稍候。","color":"red"}
execute if score #state fbo_state matches 3 run return 0
# 若其他玩法占用开场计划或正在运行，提前给出 [RIMS] 提示，避免弹出无效菜单。
execute if score plan_phase rims_plan matches 1..5 run tellraw @s [{"text":"[RIMS] 已有一场开场计划在进行（玩法 ","color":"red"},{"score":{"name":"plan_game","objective":"rims_plan"}},{"text":"）。先等它结束，或用占用中那个玩法的 stop 命令中止。","color":"red"}]
execute if score plan_phase rims_plan matches 1..5 run return 0
scoreboard players set req_game rims_plan 5
scoreboard players set req_force rims_plan 0
function rims:plan/taken
execute if score #busy rims_plan matches 1 run tellraw @s [{"text":"[RIMS] 已有对局或开场在进行（玩法 ","color":"red"},{"score":{"name":"#busy_id","objective":"rims_plan"}},{"text":"）。先结束它（用那个玩法的 stop 命令），再开这一局。","color":"red"}]
execute if score #busy rims_plan matches 1 run return 0
tellraw @s [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"请选择本局模式（点击后开启 60 秒报名）：","color":"yellow"}]
tellraw @s [{"text":"[随机模式] ","color":"light_purple","bold":true,"click_event":{"action":"run_command","command":"/function fbo:start/random"},"hover_event":{"action":"show_text","value":"发车时随机抽取 to_death 或 to_top"}},{"text":"[to_death] ","color":"gold","bold":true,"click_event":{"action":"run_command","command":"/function fbo:start/to_death"},"hover_event":{"action":"show_text","value":"最后存活者获胜"}},{"text":"[to_top]","color":"aqua","bold":true,"click_event":{"action":"run_command","command":"/function fbo:start/to_top"},"hover_event":{"action":"show_text","value":"限时最高分获胜：击落对手 +1 分并立即复活"}}]
tellraw @s [{"text":"当前地图编号：","color":"gray"},{"score":{"name":"map","objective":"fbo_cfg"},"color":"yellow"},{"text":"（发车时生效；用 /function fbo:map/list 查看已注册地图，用 /scoreboard players set map fbo_cfg <编号> 选择）","color":"gray"}]
