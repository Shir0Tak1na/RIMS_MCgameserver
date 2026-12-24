# 报名阶段调用：取消本次报名；对局阶段调用：中止当前对局并送回所有参赛者。
execute if score #state fbo_state matches 2 run function fbo:lobby/signup_cancel
execute if score #state fbo_state matches 2 run return 0
execute unless score #state fbo_state matches 1 run tellraw @a {"text":"[FBO] 当前没有进行中的对局。","color":"gray"}
execute unless score #state fbo_state matches 1 run return 0
schedule clear fbo:game/tick
scoreboard players set #state fbo_state 0
execute if score #mode fbo_tmp matches 1 run scoreboard objectives setdisplay sidebar rims_hud
tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"对局已被管理员中止。","color":"red"}]
execute as @a[tag=fbo_participant] run function fbo:player/release
tag @a[tag=fbo_winner] remove fbo_winner
# 中止时同样清掉调试局标记和全局开关。
tag @a remove fbo_debug_admin
scoreboard players set #debug fbo_tmp 0
# 地图接口：当前地图可选的清理钩子（清除自建实体、特殊方块等）。
execute in fbo:arena run function #fbo:map/cleanup
# 中止时同样清掉本局掉落的箭和物品。
execute in fbo:arena run function fbo:arena/clear_drops
# 中止时同时清掉临时羊毛和对应追踪标记，避免残留在场地上。
execute in fbo:arena run function fbo:blocks/clear_all
# 所有玩家离开后再释放 FBO 的区块票据。
execute in fbo:arena run function fbo:arena/release_chunks
