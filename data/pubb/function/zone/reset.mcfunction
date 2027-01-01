# 整局/中止清理。新区域只在内存/记分板，不热迁移旧对局。
execute in pubb:arena run worldborder damage amount 0
execute in pubb:arena run worldborder set 10000000
scoreboard players set #border_on rims_game 0
scoreboard players set #glow_on rims_game 0
execute in pubb:arena run worldborder center 0 0
# 只清 zone 自己的旧计分板数据；safe_zone 与 bomb/loot/final 等模块共用，禁止 reset *。
scoreboard players reset phasepre_time safe_zone
scoreboard players reset phase0_time safe_zone
scoreboard players reset phase1_time safe_zone
scoreboard players reset phase2_time safe_zone
scoreboard players reset phase3_time safe_zone
scoreboard players reset phase4_time safe_zone
scoreboard players reset phasebare_time safe_zone
scoreboard players reset size_x safe_zone
scoreboard players reset size_z safe_zone
scoreboard players reset size_r safe_zone
scoreboard players reset #prep_half safe_zone
scoreboard players reset #prep_quarter safe_zone
scoreboard players reset #p1_half safe_zone
scoreboard players reset #p1_quarter safe_zone
scoreboard players reset #p1_air safe_zone
scoreboard players reset #p1_sec safe_zone
scoreboard players reset #p2_half safe_zone
scoreboard players reset #p2_quarter safe_zone
scoreboard players reset #p2_air safe_zone
scoreboard players reset #p2_sec safe_zone
scoreboard players reset #p3_half safe_zone
scoreboard players reset #p3_quarter safe_zone
scoreboard players reset #p3_air safe_zone
scoreboard players reset #p3_sec safe_zone
scoreboard players reset #p4_half safe_zone
scoreboard players reset #p4_quarter safe_zone
scoreboard players reset #p4_air safe_zone
scoreboard players reset #p4_sec safe_zone
scoreboard players reset #shrink_red safe_zone
scoreboard players reset #two safe_zone
scoreboard players reset #three safe_zone
scoreboard players reset #100 safe_zone
scoreboard players reset #cx safe_zone
scoreboard players reset #cz safe_zone
# 权威区域/规划/玩家暴露数据全部清空（zone_id 的对局编号保留并继续递增）
scoreboard players reset * zone_state
scoreboard players reset * zone_calc
scoreboard players reset * zone_exposure
scoreboard players reset * zone_join
data remove storage pubb:zone/area final_center
data remove storage pubb:zone/fx args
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
# 清掉所有还在排队的旧计时链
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
# 旧版靠 armor_stand 标记存圈心；新系统不再创建，但清理旧局/旧存档残留
execute in pubb:arena run kill @e[type=armor_stand,tag=zonez_centre]
