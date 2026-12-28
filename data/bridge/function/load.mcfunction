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
# 重载时仅在正式入场/对局阶段（3..5）保持接管；空闲或报名/倒计时（0..2）则幂等释放。
execute if score state br_state matches 3..5 run function bridge:gamerule/acquire
execute unless score state br_state matches 3..5 run function bridge:gamerule/release
# 兜底自愈：这两个只在特定流程里写的旗子一旦卡住，会静默废掉「至少 x 人」的守卫（#test）
# 与单人判负（#n）。/reload 时压回初值，别让上一次调试的残留带进下一局。
scoreboard players set #test br_tmp 0
execute unless score state br_state matches 1.. run scoreboard players set #n br_tmp 0
execute if score state br_state matches 1.. run function bridge:ui/acquire_sidebar
execute unless score state br_state matches 1.. run function bridge:ui/release_sidebar
scoreboard players set #20 br_tmp 20

# 场地就绪标记每次 /reload 强制作废：
#   #ready=1 时 game/start_build 会「跳过重建、直接用备份 restore」；而备份区坐标在
#   2026-12-14 维度迁移时从 z -262..-150 改到了 z 200..312，旧备份并不在那个位置，
#   restore 会把整片场地 clone 成空气——这就是「地图生成不正常」的直接原因。
scoreboard players set #ready br_tmp 0
