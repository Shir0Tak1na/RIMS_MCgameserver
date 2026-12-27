# rims:plan countdown_start 钩子（非宏）：仅报名模式广播统一报名入口与 FBO 模式说明（由 rims:plan/tick 驱动计时）。
execute unless score plan_mode rims_plan matches 1 run return 0
function fbo:signup/limits
function rims:signup/announce
execute if score mode fbo_cfg matches 0 run tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"时间到后至少 ","color":"gray"},{"score":{"name":"min_players","objective":"fbo_cfg"},"color":"yellow"},{"text":" 人即自动发车；本局模式：","color":"gray"},{"text":"to_death","color":"gold","bold":true},{"text":" — 最后存活者获胜。","color":"gray"}]
execute if score mode fbo_cfg matches 1 run tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"时间到后至少 ","color":"gray"},{"score":{"name":"min_players","objective":"fbo_cfg"},"color":"yellow"},{"text":" 人即自动发车；本局模式：","color":"gray"},{"text":"to_top","color":"gold","bold":true},{"text":" — 限时 ","color":"gray"},{"score":{"name":"top_duration","objective":"fbo_cfg"},"color":"yellow"},{"text":" 秒，最高分获胜。","color":"gray"}]
execute if score mode fbo_cfg matches 2 run tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"时间到后至少 ","color":"gray"},{"score":{"name":"min_players","objective":"fbo_cfg"},"color":"yellow"},{"text":" 人即自动发车；本局模式：","color":"gray"},{"text":"random","color":"light_purple","bold":true},{"text":" — 发车时随机抽取 to_death 或 to_top。","color":"gray"}]
tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"管理员可用 ","color":"gray"},{"text":"/function fbo:stop","color":"yellow"},{"text":" 取消报名。","color":"gray"}]
