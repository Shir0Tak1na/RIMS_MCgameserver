scoreboard players set #hud_src rims_game 5
bossbar set phase_bar0 visible false
bossbar set phase_bar4 visible true
bossbar set phase_bar4 players @a

# 阶段开场提示（每阶段只播一次）
execute unless score #ann4 rims_game matches 1 run tellraw @a {"text":"阶段4 开始：","color":"aqua","extra":[{"score":{"name":"#p4_sec","objective":"safe_zone"}},{"text":" 秒后开始缩圈"}]}
execute unless score #ann4 rims_game matches 1 run scoreboard players set #bomb_fb safe_zone 1800
execute unless score #ann4 rims_game matches 1 run scoreboard players set #bomb_done safe_zone 0
# 本阶段随机时间触发一次轰炸：窗口 = 等待 + 缩圈（不避开缩圈）
execute unless score #ann4 rims_game matches 1 run scoreboard players operation #bomb_win safe_zone = phase4_time safe_zone
execute unless score #ann4 rims_game matches 1 run scoreboard players operation #bomb_shrink safe_zone = cfg_s4 rims_cfg
execute unless score #ann4 rims_game matches 1 run scoreboard players operation #bomb_shrink safe_zone *= #20 rims_cfg
execute unless score #ann4 rims_game matches 1 run scoreboard players operation #bomb_win safe_zone += #bomb_shrink safe_zone
execute unless score #ann4 rims_game matches 1 run function pubb:bomb/plan
execute unless score #ann4 rims_game matches 1 run scoreboard players set #ann4 rims_game 1

scoreboard players remove phase4_time safe_zone 1

# 颜色：剩一半转黄，剩四分之一转红
execute if score phase4_time safe_zone > #p4_half safe_zone run bossbar set phase_bar4 color green
execute if score phase4_time safe_zone <= #p4_half safe_zone if score phase4_time safe_zone > #p4_quarter safe_zone run bossbar set phase_bar4 color yellow
execute if score phase4_time safe_zone <= #p4_quarter safe_zone run bossbar set phase_bar4 color red

# 剩 10 秒提示
execute if score phase4_time safe_zone matches 200 run tellraw @a {"text":"10 秒后限制游戏区域！","color":"red"}

# 空投：本阶段 2/3 处
execute unless score cfg_a4on rims_cfg matches 0 if score phase4_time safe_zone = #p4_air safe_zone run function pubb:loot/dropinfo

# 归零：收圈 + 进下一阶段
execute if score phase4_time safe_zone matches 0 run tellraw @a {"text":"Restricting Game Area...","color":"gold","italic":true}
execute if score phase4_time safe_zone matches 0 run function pubb:zone/restrict
execute if score phase4_time safe_zone matches 0 run schedule function pubb:zone/phase_end 1t
# 终局面板的 phase_bare 就是第五次普通缩圈（→11x11）的进度条；然后才进入 DM 等待与→0×0

execute if score phase4_time safe_zone matches 1.. run schedule function pubb:zone/phase4 1t
