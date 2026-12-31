# 掉线宽限（10 秒）到期：把离线未归者按退赛处理，只保留在线存活/已淘汰/返场候选参与后续判定。
# 同时推进会话号并刷新在线参赛者，使掉线者之后即使重连也属于旧会话，会被 cleanup_stale 送回等待区。
scoreboard players operation #roster swon_tmp = #alive swon_tmp
scoreboard players operation #roster swon_tmp += #elim swon_tmp
scoreboard players operation #roster swon_tmp += #pending swon_tmp
scoreboard players add #swon_session rims_roster 1
execute as @a[tag=swon_participant] run scoreboard players operation @s rims_roster = #swon_session rims_roster
scoreboard players set #missing swon_tmp 0
scoreboard players set #dc_clock swon_tmp 0
tellraw @a {"text":"[天弃之子] 有参赛者掉线超过 10 秒，已按退赛处理。","color":"yellow"}
