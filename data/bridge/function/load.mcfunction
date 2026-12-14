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
scoreboard objectives add br_arrows_last dummy
function bridge:config/init
execute unless score state br_state matches 1.. run scoreboard players set state br_state 0
# 兜底自愈：这两个只在特定流程里写的旗子一旦卡住，会静默废掉「至少 x 人」的守卫（#test）
# 与单人判负（#n）。/reload 时压回初值，别让上一次调试的残留带进下一局。
scoreboard players set #test br_tmp 0
execute unless score state br_state matches 1.. run scoreboard players set #n br_tmp 0
execute if score state br_state matches 1.. run scoreboard objectives setdisplay sidebar br_score
scoreboard players set #20 br_tmp 20
