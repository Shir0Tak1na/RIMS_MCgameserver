execute in pubb:arena run worldborder set 10000000
scoreboard players set #border_on rims_game 0
scoreboard players set #glow_on rims_game 0
execute in pubb:arena run worldborder center 0 0 
# 不再删除 objective：只清数值，避免下次阶段函数 unknown objective
scoreboard players reset * safe_zone
scoreboard players set #hud_src rims_game 0
bossbar set phase_bar0 visible false
bossbar set phase_bar1 visible false
bossbar set phase_bar2 visible false
bossbar set phase_bar3 visible false
bossbar set phase_bar4 visible false
bossbar set phase_barpre visible false
bossbar set phase_bare visible false
bossbar remove phase_barpre
bossbar remove phase_bar0
bossbar remove phase_bar1
bossbar remove phase_bar2
bossbar remove phase_bar3
bossbar remove phase_bar4
bossbar remove phase_bare
# 清掉所有还在排队的计时链，避免重置后残留的 schedule 继续跑
schedule clear pubb:zone/phase_pre
schedule clear pubb:zone/phase0
schedule clear pubb:zone/phase1
schedule clear pubb:zone/phase2
schedule clear pubb:zone/phase3
schedule clear pubb:zone/phase4
schedule clear pubb:zone/phase_end
schedule clear pubb:zone/phase_final
schedule clear pubb:zone/deathmatch/wait
schedule clear pubb:zone/deathmatch/shrink
schedule clear pubb:bomb/drop
schedule clear pubb:final/drop
execute in pubb:arena run kill @e[type=armor_stand,tag=zonez_centre,limit=100,sort=nearest]
bossbar remove phase_barwait
