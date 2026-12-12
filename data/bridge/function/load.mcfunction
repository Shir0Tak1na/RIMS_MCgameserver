gamerule max_block_modifications 20000000
scoreboard objectives add br_state dummy
scoreboard objectives add br_cfg dummy
scoreboard objectives add br_score dummy "战桥"
scoreboard objectives add br_time dummy
scoreboard objectives add br_death deathCount
scoreboard objectives add br_y dummy
scoreboard objectives add br_tmp dummy
scoreboard objectives add br_respawn dummy
scoreboard objectives add br_arrow dummy
scoreboard objectives add br_arrows dummy
function bridge:config/init
execute unless score state br_state matches 1.. run scoreboard players set state br_state 0
execute if score state br_state matches 1.. run scoreboard objectives setdisplay sidebar br_score
scoreboard players set #20 br_tmp 20
