# 取消报名 / 计划 abort：作废旧建图回调与自动发车；人本来就在主世界等待区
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
tellraw @a {"text":"[天弃之子] 报名已取消，所有人留在等待区。","color":"gray"}
