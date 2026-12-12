# 停掉 zonez 的整条计时链（不动画面），用于比赛结束时
# 不这么做的话，冠军产生后缩圈还会继续跑满四个阶段，边界一直缩、聊天一直刷
schedule clear zonez:zphasepre
schedule clear zonez:zphase0
schedule clear zonez:zphase1
schedule clear zonez:zphase2
schedule clear zonez:zphase3
schedule clear zonez:zphase4
schedule clear zonez:zphaseend
schedule clear zonez:zphasefinal
schedule clear zonez:zdeathmatch_wait
schedule clear zonez:zdeathmatch_shrink
# 比赛结束：停掉终局空投链与轰炸状态
schedule clear rims:final_drop
schedule clear rims:final_tick
schedule clear rims:final_lava_step
kill @e[type=minecraft:text_display,tag=rims_dmg]
kill @e[type=minecraft:wither_skull,tag=rims_final_skull]
kill @e[type=minecraft:wither_skull,tag=rims_final_black_skull]
scoreboard players set #bomb_state safe_zone 0
# 比赛已经结束，先关掉边界伤害，避免结算画面里还一直掉血
worldborder damage amount 0
execute as @a run attribute @s minecraft:scale modifier remove rims:mushroom_scale
scoreboard players set @a mushroom_expire 0
bossbar set phase_barpre visible false
bossbar set phase_bar0 visible false
bossbar set phase_bar1 visible false
bossbar set phase_bar2 visible false
bossbar set phase_bar3 visible false
bossbar set phase_bar4 visible false
bossbar set phase_bare visible false
