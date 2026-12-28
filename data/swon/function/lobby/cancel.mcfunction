# 计划 abort（天弃之子）：作废旧建图回调与自动发车；保留统一报名名单（rims_signup_pending/game=4）。
# 若取消原因已由 rims:signup/admit_check 或 finish 播报，则 #abort_silent=1 时静默，避免重复提示。
execute if score #abort_silent rims_signup matches 0 run tellraw @a {"text":"[天弃之子] 报名/备场已取消，未发车；报名名单保留。","color":"gray"}
scoreboard players set #abort_silent rims_signup 1
function rims:music/stop
scoreboard players set #autostart swon_map 0
schedule clear swon:arena/build
schedule clear swon:arena/clear_step
schedule clear swon:arena/step
schedule clear swon:arena/fill_under
schedule clear swon:arena/fill_under2
schedule clear swon:arena/fill_under3
schedule clear swon:arena/fill_under4
schedule clear swon:arena/done
data remove storage swon:arena job
scoreboard players set #state swon_state 0
scoreboard players set #lobby_timer swon_tmp 0
tag @a remove swon_participant
tag @a remove swon_alive
tag @a remove swon_in_arena
function swon:arena/release
function swon:ui/cleanup
# 本钩子已消费静默标记，复位供下一场使用
scoreboard players set #abort_silent rims_signup 0
