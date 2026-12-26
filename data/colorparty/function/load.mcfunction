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
execute if score state cp_state matches 1.. run function colorparty:ui/acquire_sidebar
execute unless score state cp_state matches 1.. run function colorparty:ui/release_sidebar
