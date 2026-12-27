function swon:signup/limits
tellraw @s [{"text":"── 天弃之子 ──","color":"dark_aqua"}]
execute if score #state swon_state matches 6 run tellraw @s [{"text":"状态：报名中  剩余 ","color":"gold"},{"score":{"name":"#lobby_sec","objective":"swon_tmp"},"color":"yellow"},{"text":" 秒  已报名 ","color":"gold"},{"score":{"name":"#lobby_n","objective":"swon_tmp"},"color":"aqua"},{"text":" 人","color":"gold"}]
execute unless score #state swon_state matches 6 run tellraw @s [{"text":"状态：","color":"gray"},{"score":{"name":"#state","objective":"swon_state"},"color":"aqua"},{"text":"  阶段：","color":"gray"},{"score":{"name":"#phase","objective":"swon_phase"},"color":"aqua"},{"text":"  剩余 tick：","color":"gray"},{"score":{"name":"#timer","objective":"swon_timer"},"color":"aqua"}]
tellraw @s [{"text":"出入场：","color":"gray"},{"text":"[报名]","color":"green","click_event":{"action":"run_command","command":"/function swon:join"}},{"text":" [退报名]","color":"gray","click_event":{"action":"run_command","command":"/function swon:leave"}},{"text":" [报名大厅]","color":"aqua","click_event":{"action":"run_command","command":"/function swon:lobby"}},{"text":" [立即发车]","color":"yellow","click_event":{"action":"run_command","command":"/function swon:start"}},{"text":" [停止]","color":"red","click_event":{"action":"run_command","command":"/function swon:stop"}}]
tellraw @s {"text":"场地：swon:arena · 中心 (119.5,119.5) · 场地 0..239 · 空闲边界直径 1024 · 开局缩到 239","color":"dark_aqua"}
function swon:cfg/dump
function rims:plan/status
# 统一报名人数/倒计时明细（与其它玩法同一套报名服务）
function rims:signup/status
