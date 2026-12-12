scoreboard players set #hud_src rims_game 1
# 人都已经进场了，这时才启用世界边界（只执行一次，否则每 tick 重置边界）
execute unless score #border_on rims_game matches 1 run function zonez:border_start
execute unless score #border_on rims_game matches 1 run scoreboard players set #border_on rims_game 1

# 第 0 阶段：开局准备 60 秒（1200 tick），边界 479，整张地图随便选点
# 归零后把边界收到 239，然后进入第一阶段
bossbar set phase_bar1 visible false
bossbar set phase_bar2 visible false
bossbar set phase_bar3 visible false
bossbar set phase_bar4 visible false
bossbar set phase_bar0 visible false
bossbar set phase_barpre visible true
bossbar set phase_barpre players @a

scoreboard players remove phasepre_time safe_zone 1

# 进度条分段动画：绿 → 黄 → 红，文案同步倒计时
execute if score phasepre_time safe_zone = #prep_half safe_zone run bossbar set phase_barpre color yellow
execute if score phasepre_time safe_zone = #prep_quarter safe_zone run bossbar set phase_barpre color red

# 剩 10 秒提示
execute if score phasepre_time safe_zone matches 200 run title @a actionbar {"text":"10 秒后开始缩圈！","color":"red","bold":true}

# 归零：边界 479 → 239；等这次缩圈真正跑完（由 zphase0 显示进度条并接力）再进第一阶段
execute if score phasepre_time safe_zone matches 0 run bossbar set phase_barpre visible false
execute if score phasepre_time safe_zone matches 0 run function zonez:shrink0
execute if score phasepre_time safe_zone matches 0 run scoreboard players set size_r safe_zone 119
execute if score phasepre_time safe_zone matches 0 run schedule function zonez:zphase0 1t

execute if score phasepre_time safe_zone matches 1.. run schedule function zonez:zphasepre 1t
