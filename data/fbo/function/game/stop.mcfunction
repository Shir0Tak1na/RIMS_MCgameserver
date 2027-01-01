# 报名/备场阶段调用：取消本次报名/备场；对局阶段调用：中止当前对局并送回所有参赛者。
execute if score #state fbo_state matches 2..3 run function fbo:lobby/signup_cancel
execute if score #state fbo_state matches 2..3 run return 0
# 兜底：若 #state=0 但 FBO 仍持有 rims:plan 残留计划槽，仅在归属 FBO 时释放（Issue #9）。
execute if score #state fbo_state matches 0 if score plan_game rims_plan matches 5 if score plan_phase rims_plan matches 1..5 run function fbo:arena/wipe_cancel
execute if score #state fbo_state matches 0 if score plan_game rims_plan matches 5 if score plan_phase rims_plan matches 1..5 run scoreboard players set #wipe_done fbo_tmp 0
execute if score #state fbo_state matches 0 if score plan_game rims_plan matches 5 if score plan_phase rims_plan matches 1..5 in fbo:arena run function fbo:arena/release_chunks
execute if score #state fbo_state matches 0 if score plan_game rims_plan matches 5 if score plan_phase rims_plan matches 1..5 run function fbo:ui/release_sidebar
execute if score #state fbo_state matches 0 if score plan_game rims_plan matches 5 if score plan_phase rims_plan matches 1..5 run function rims:plan/release
execute if score #state fbo_state matches 0 if score plan_game rims_plan matches 5 if score plan_phase rims_plan matches 1..5 run tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"已清理残留的 FBO 开场计划槽。","color":"yellow"}]
execute if score #state fbo_state matches 0 if score plan_game rims_plan matches 5 if score plan_phase rims_plan matches 1..5 run return 0
execute unless score #state fbo_state matches 1 run tellraw @a {"text":"[FBO] 当前没有进行中的对局。","color":"gray"}
execute unless score #state fbo_state matches 1 run return 0
schedule clear fbo:game/tick
scoreboard players set #state fbo_state 0
scoreboard players set #roster fbo_tmp 0
# 通过 RIMS 侧栏所有权服务幂等释放侧栏（不硬编码 rims_hud）。
function fbo:ui/release_sidebar
tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"对局已被管理员中止。","color":"red"}]
execute as @a[tag=fbo_participant] run function fbo:player/release
tag @a[tag=fbo_winner] remove fbo_winner
# 中止时同样清掉调试局标记和全局开关。
tag @a remove fbo_debug_admin
scoreboard players set #debug fbo_tmp 0
# 地图接口：当前地图可选的清理钩子（清除自建实体、特殊方块等）。
execute in fbo:arena run function #fbo:map/cleanup
scoreboard players set #map_ok fbo_tmp 0
# 中止时同样清掉本局掉落的箭和物品。
execute in fbo:arena run function fbo:arena/clear_drops
# 中止时同时清掉临时羊毛和对应追踪标记，避免残留在场地上。
execute in fbo:arena run function fbo:blocks/clear_all
# 所有玩家离开后再释放 FBO 的区块票据。
execute in fbo:arena run function fbo:arena/release_chunks
# 仅在 FBO 自己持有 rims:plan 槽位时释放（Issue #9）。
execute if score plan_game rims_plan matches 5 if score plan_phase rims_plan matches 1..5 run function rims:plan/release
