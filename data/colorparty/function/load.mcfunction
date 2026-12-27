gamerule max_block_modifications 20000000
scoreboard objectives add cp_state dummy
scoreboard objectives add cp_cfg dummy
scoreboard objectives add cp_round dummy
scoreboard objectives add cp_time dummy
scoreboard objectives add cp_tmp dummy
scoreboard objectives add cp_count dummy
scoreboard objectives add cp_y dummy
scoreboard objectives add cp_death deathCount
scoreboard objectives add cp_hud dummy "色盲派对"
function colorparty:config/init
execute unless score state cp_state matches 1.. run scoreboard players set state cp_state 0
# 重载时：空闲则幂等释放；若已入场对局（3..6）则保持接管且不覆盖原快照；
# 若处于 1..2 且已持有 pvp 所有权（如 mode2 直开已过 join_all），则保持接管。
execute if score state cp_state matches 0 run function colorparty:gamerule/release
execute if score state cp_state matches 3..6 run function colorparty:gamerule/acquire
execute if score state cp_state matches 1..2 if data storage rims:gr owners.pvp[{owner:"colorparty"}] run function colorparty:gamerule/acquire
execute if score state cp_state matches 1.. run function colorparty:ui/acquire_sidebar
execute unless score state cp_state matches 1.. run function colorparty:ui/release_sidebar
