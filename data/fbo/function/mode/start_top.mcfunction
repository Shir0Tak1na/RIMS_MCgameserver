# to_top 开局：把 top_duration 秒换算为 tick，通过 RIMS 侧栏所有权服务申请 fbo_score，并给参赛者持续回血。
scoreboard players set #20 fbo_tmp 20
scoreboard players operation #top_total fbo_tmp = top_duration fbo_cfg
scoreboard players operation #top_total fbo_tmp *= #20 fbo_tmp
scoreboard players set #top_left fbo_tmp 0
function fbo:ui/acquire_score
execute as @a[tag=fbo_participant] run effect give @s minecraft:regeneration infinite 4 true
# 管理员调试局：调用者在开局（prepare_player 清零之后）直接获得 1 分，其他参赛者保持 0 分。
execute if score #debug fbo_tmp matches 1 as @a[tag=fbo_debug_admin] run scoreboard players set @s fbo_score 1
