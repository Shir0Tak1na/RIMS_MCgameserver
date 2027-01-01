# 终局公共清理：取消循环、释放侧栏所有权、送回参赛者、清掉落物、释放区块票据。
schedule clear fbo:game/tick
scoreboard players set #state fbo_state 0
scoreboard players set #roster fbo_tmp 0
function fbo:ui/release_sidebar
execute as @a[tag=fbo_participant] run function fbo:player/release
tag @a[tag=fbo_winner] remove fbo_winner
tag @a remove fbo_fall_victim
# 本局若为管理员调试局，一并清掉调试标记，确保下一局回到正常规则。
tag @a remove fbo_debug_admin
scoreboard players set #debug fbo_tmp 0
# 地图接口：当前地图可选的清理钩子（清除自建实体、特殊方块等）。
execute in fbo:arena run function #fbo:map/cleanup
scoreboard players set #map_ok fbo_tmp 0
# 清掉本局天空掉落的箭和地面上的掉落物。
execute in fbo:arena run function fbo:arena/clear_drops
# 清掉本局尚未自然消失的临时羊毛和对应追踪标记。
execute in fbo:arena run function fbo:blocks/clear_all
# 所有玩家离开后再释放 FBO 的区块票据。
execute in fbo:arena run function fbo:arena/release_chunks
# 仅在 FBO 自己持有 rims:plan 槽位时释放（Issue #9）。
execute if score plan_game rims_plan matches 5 if score plan_phase rims_plan matches 1..5 run function rims:plan/release
