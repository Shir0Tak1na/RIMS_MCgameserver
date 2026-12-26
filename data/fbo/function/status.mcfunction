# 查询 FBO 状态。只读，不改变比赛。
function fbo:load
function fbo:signup/limits
function rims:signup/count
scoreboard players operation #pending fbo_tmp = #pending rims_signup
execute store result score #alive fbo_tmp run execute if entity @a[tag=fbo_alive]
execute store result score #participants fbo_tmp run execute if entity @a[tag=fbo_participant]
tellraw @s [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"Force Back Others","color":"white"}]
execute if score #state fbo_state matches 0 run tellraw @s [{"text":"状态：","color":"gray"},{"text":"空闲","color":"green"},{"text":"　候场：","color":"gray"},{"score":{"name":"#pending","objective":"fbo_tmp"},"color":"yellow"},{"text":" 人","color":"gray"}]
execute if score #state fbo_state matches 2 run tellraw @s [{"text":"状态：","color":"gray"},{"text":"报名中","color":"gold"},{"text":"　剩余：","color":"gray"},{"score":{"name":"#signup","objective":"fbo_tmp"},"color":"aqua"},{"text":" 秒　已报名：","color":"gray"},{"score":{"name":"#pending","objective":"fbo_tmp"},"color":"yellow"},{"text":" 人","color":"gray"}]
execute if score #state fbo_state matches 3 run tellraw @s [{"text":"状态：","color":"gray"},{"text":"备场清场中","color":"light_purple"},{"text":"　候场：","color":"gray"},{"score":{"name":"#pending","objective":"fbo_tmp"},"color":"yellow"},{"text":" 人","color":"gray"}]
execute if score #state fbo_state matches 1 run tellraw @s [{"text":"状态：","color":"gray"},{"text":"进行中","color":"gold"},{"text":"　存活：","color":"gray"},{"score":{"name":"#alive","objective":"fbo_tmp"},"color":"yellow"},{"text":" / 参赛：","color":"gray"},{"score":{"name":"#participants","objective":"fbo_tmp"},"color":"yellow"},{"text":" 人","color":"gray"}]
execute if score #state fbo_state matches 1 run tellraw @s [{"text":"已进行：","color":"gray"},{"score":{"name":"#elapsed","objective":"fbo_tmp"},"color":"aqua"},{"text":" tick（20 tick = 1 秒）","color":"gray"}]
execute if score #state fbo_state matches 0 if score mode fbo_cfg matches 0 run tellraw @s [{"text":"模式：","color":"gray"},{"text":"to_death","color":"gold"},{"text":"（最后存活者获胜）","color":"gray"}]
execute if score #state fbo_state matches 0 if score mode fbo_cfg matches 1 run tellraw @s [{"text":"模式：","color":"gray"},{"text":"to_top","color":"gold"},{"text":"（限时 ","color":"gray"},{"score":{"name":"top_duration","objective":"fbo_cfg"},"color":"yellow"},{"text":" 秒，最高分获胜）","color":"gray"}]
execute if score #state fbo_state matches 0 if score mode fbo_cfg matches 2 run tellraw @s [{"text":"模式：","color":"gray"},{"text":"random","color":"light_purple"},{"text":"（发车时随机抽取 to_death 或 to_top）","color":"gray"}]
execute if score #state fbo_state matches 2 if score mode fbo_cfg matches 0 run tellraw @s [{"text":"模式：","color":"gray"},{"text":"to_death","color":"gold"},{"text":"（最后存活者获胜）","color":"gray"}]
execute if score #state fbo_state matches 2 if score mode fbo_cfg matches 1 run tellraw @s [{"text":"模式：","color":"gray"},{"text":"to_top","color":"gold"},{"text":"（限时 ","color":"gray"},{"score":{"name":"top_duration","objective":"fbo_cfg"},"color":"yellow"},{"text":" 秒，最高分获胜）","color":"gray"}]
execute if score #state fbo_state matches 2 if score mode fbo_cfg matches 2 run tellraw @s [{"text":"模式：","color":"gray"},{"text":"random","color":"light_purple"},{"text":"（发车时随机抽取 to_death 或 to_top）","color":"gray"}]
execute if score #state fbo_state matches 3 if score mode fbo_cfg matches 0 run tellraw @s [{"text":"模式：","color":"gray"},{"text":"to_death","color":"gold"},{"text":"（最后存活者获胜）","color":"gray"}]
execute if score #state fbo_state matches 3 if score mode fbo_cfg matches 1 run tellraw @s [{"text":"模式：","color":"gray"},{"text":"to_top","color":"gold"},{"text":"（限时 ","color":"gray"},{"score":{"name":"top_duration","objective":"fbo_cfg"},"color":"yellow"},{"text":" 秒，最高分获胜）","color":"gray"}]
execute if score #state fbo_state matches 3 if score mode fbo_cfg matches 2 run tellraw @s [{"text":"模式：","color":"gray"},{"text":"random","color":"light_purple"},{"text":"（发车时随机抽取 to_death 或 to_top）","color":"gray"}]
execute if score #state fbo_state matches 1 if score #mode fbo_tmp matches 0 run tellraw @s [{"text":"模式：","color":"gray"},{"text":"to_death","color":"gold"},{"text":"（最后存活者获胜）","color":"gray"}]
execute if score #state fbo_state matches 1 if score #mode fbo_tmp matches 1 run tellraw @s [{"text":"模式：","color":"gray"},{"text":"to_top","color":"gold"},{"text":"　剩余：","color":"gray"},{"score":{"name":"#top_left","objective":"fbo_tmp"},"color":"aqua"},{"text":" 秒","color":"gray"}]
execute if score #state fbo_state matches 1 run tellraw @s [{"text":"地图编号：","color":"gray"},{"score":{"name":"#map","objective":"fbo_tmp"},"color":"yellow"},{"text":"（用 /function fbo:map/list 查看已注册地图）","color":"dark_gray"}]
execute unless score #state fbo_state matches 1 run tellraw @s [{"text":"地图编号：","color":"gray"},{"score":{"name":"map","objective":"fbo_cfg"},"color":"yellow"},{"text":"（发车时解析；/function fbo:map/list 查看已注册地图）","color":"dark_gray"}]
execute if score #state fbo_state matches 1 if score #debug fbo_tmp matches 1 run tellraw @s [{"text":"对局类型：","color":"gray"},{"text":"管理员调试局","color":"light_purple"},{"text":"（到点判定调用者获胜）","color":"gray"}]
