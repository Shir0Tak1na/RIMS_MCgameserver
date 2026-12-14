# 创建记分板，全局当中最重要的计分板，兼顾计时器和设置世界中心的功能。
# safe_zone 由 rims:load 统一创建（这里不再 add，避免每局报 already exists）
#提前准备好进度条。
bossbar add phase_bar1 {"text":"- Phase 1 -","color":"white","bold":true}
bossbar set phase_bar1 style progress
bossbar set phase_bar1 max 2400
bossbar set phase_bar1 players @a
bossbar set phase_bar1 visible false

bossbar add phase_bar2 {"text":"- Phase 2 -","color":"white","bold":true}
bossbar set phase_bar2 style progress
bossbar set phase_bar2 max 1800
bossbar set phase_bar2 players @a
bossbar set phase_bar2 visible false

bossbar add phase_bar3 {"text":"- Phase 3 -","color":"white","bold":true}
bossbar set phase_bar3 style progress
bossbar set phase_bar3 max 1200
bossbar set phase_bar3 players @a
bossbar set phase_bar3 visible false

bossbar add phase_bar4 {"text":"- Phase 4 -","color":"white","bold":true}
bossbar set phase_bar4 style progress
bossbar set phase_bar4 max 600
bossbar set phase_bar4 players @a
bossbar set phase_bar4 visible false

bossbar add phase_bar0 {"text":"Restricting Area...","color":"blue","bold":true}
bossbar set phase_bar0 style progress
bossbar set phase_bar0 max 300
bossbar set phase_bar0 color blue
bossbar set phase_bar0 players @a
bossbar set phase_bar0 visible false


# 设置记分板各阶段时间，phase0的时间在各阶段文件中调用。（600 ticks = 30 seconds）
# 常量 2：用来把整数坐标换算成方块中心（x + 0.5）
scoreboard players set #two safe_zone 2
scoreboard players operation phase1_time safe_zone = cfg_p1 rims_cfg
scoreboard players operation phase1_time safe_zone *= #20 rims_cfg
scoreboard players operation phase2_time safe_zone = cfg_p2 rims_cfg
scoreboard players operation phase2_time safe_zone *= #20 rims_cfg
scoreboard players operation phase3_time safe_zone = cfg_p3 rims_cfg
scoreboard players operation phase3_time safe_zone *= #20 rims_cfg
scoreboard players operation phase4_time safe_zone = cfg_p4 rims_cfg
scoreboard players operation phase4_time safe_zone *= #20 rims_cfg
scoreboard players set phase0_time safe_zone 0
scoreboard players operation phasepre_time safe_zone = cfg_prep rims_cfg
scoreboard players operation phasepre_time safe_zone *= #20 rims_cfg

# 阶段派生量：一半 / 四分之一 / 空投点(2/3) / 秒数；同时清掉开场播报标记
scoreboard players set #three safe_zone 3
scoreboard players set #100 safe_zone 100
scoreboard players operation #p1_half safe_zone = phase1_time safe_zone
scoreboard players operation #p1_half safe_zone /= #two safe_zone
scoreboard players operation #p1_quarter safe_zone = #p1_half safe_zone
scoreboard players operation #p1_quarter safe_zone /= #two safe_zone
scoreboard players operation #p1_air safe_zone = phase1_time safe_zone
scoreboard players operation #p1_air safe_zone *= cfg_a1p rims_cfg
scoreboard players operation #p1_air safe_zone /= #100 safe_zone
scoreboard players operation #p1_sec safe_zone = phase1_time safe_zone
scoreboard players operation #p1_sec safe_zone /= #20 rims_cfg
scoreboard players set #ann1 rims_game 0
scoreboard players operation #p2_half safe_zone = phase2_time safe_zone
scoreboard players operation #p2_half safe_zone /= #two safe_zone
scoreboard players operation #p2_quarter safe_zone = #p2_half safe_zone
scoreboard players operation #p2_quarter safe_zone /= #two safe_zone
scoreboard players operation #p2_air safe_zone = phase2_time safe_zone
scoreboard players operation #p2_air safe_zone *= cfg_a2p rims_cfg
scoreboard players operation #p2_air safe_zone /= #100 safe_zone
scoreboard players operation #p2_sec safe_zone = phase2_time safe_zone
scoreboard players operation #p2_sec safe_zone /= #20 rims_cfg
scoreboard players set #ann2 rims_game 0
scoreboard players operation #p3_half safe_zone = phase3_time safe_zone
scoreboard players operation #p3_half safe_zone /= #two safe_zone
scoreboard players operation #p3_quarter safe_zone = #p3_half safe_zone
scoreboard players operation #p3_quarter safe_zone /= #two safe_zone
scoreboard players operation #p3_air safe_zone = phase3_time safe_zone
scoreboard players operation #p3_air safe_zone *= cfg_a3p rims_cfg
scoreboard players operation #p3_air safe_zone /= #100 safe_zone
scoreboard players operation #p3_sec safe_zone = phase3_time safe_zone
scoreboard players operation #p3_sec safe_zone /= #20 rims_cfg
scoreboard players set #ann3 rims_game 0
scoreboard players operation #p4_half safe_zone = phase4_time safe_zone
scoreboard players operation #p4_half safe_zone /= #two safe_zone
scoreboard players operation #p4_quarter safe_zone = #p4_half safe_zone
scoreboard players operation #p4_quarter safe_zone /= #two safe_zone
scoreboard players operation #p4_air safe_zone = phase4_time safe_zone
scoreboard players operation #p4_air safe_zone *= cfg_a4p rims_cfg
scoreboard players operation #p4_air safe_zone /= #100 safe_zone
scoreboard players operation #p4_sec safe_zone = phase4_time safe_zone
scoreboard players operation #p4_sec safe_zone /= #20 rims_cfg
scoreboard players set #ann4 rims_game 0

# 各阶段进度条上限跟着配置走
scoreboard players operation #prep_half safe_zone = phasepre_time safe_zone
scoreboard players operation #prep_half safe_zone /= #two safe_zone
scoreboard players operation #prep_quarter safe_zone = #prep_half safe_zone
scoreboard players operation #prep_quarter safe_zone /= #two safe_zone

# 开局准备阶段（第 0 阶段）的进度条
bossbar add phase_barpre {"text":"- Prepare -","color":"green","bold":true}
bossbar set phase_barpre style progress
bossbar set phase_barpre color green
# 每局开始把名字重置回初始状态（否则上一局停在 "5s" 的红条会留下来）
bossbar set phase_barpre name {"text":"- Prepare -","color":"green","bold":true}
bossbar set phase_barpre players @a
bossbar set phase_barpre visible false

# 终局面板只在这里创建一次，避免 zphaseend 每次重复 add 报错
bossbar add phase_bare {"text":"- Final Stage -","color":"red","bold":true}
bossbar set phase_bare style progress
bossbar set phase_bare max 300
bossbar set phase_bare color red
bossbar set phase_bare players @a
bossbar set phase_bare visible false

# 设置世界边界初始值在计分板的数值，显示时用于debug
scoreboard players set size_x safe_zone 0
scoreboard players set size_z safe_zone 0
scoreboard players set size_r safe_zone 239


#这里是标识计分板信息，用于debug
scoreboard players display name phase1_time safe_zone {"text":"Phase1 Time","color":"green"}
scoreboard players display name phase2_time safe_zone {"text":"Phase2 Time","color":"yellow"}
scoreboard players display name phase3_time safe_zone {"text":"Phase3 Time","color":"gold"}
scoreboard players display name phase4_time safe_zone {"text":"Phase4 Time","color":"red"}
scoreboard players display name phase0_time safe_zone {"text":"Phase0 Time","color":"white","bold":true}

# 世界边界不在这里设：建图和准备区都在边界外，提前设会让那些区块被暂停刷新
# 真正的边界由 pubb:zone/border_start 在入场（准备阶段开始）时启用

# 准备期边界 479（半径 239.5），圈心在地图中心 -1 ± 60 之间随机。
# 479 的半宽 239.5 ≥ 120 + 60，所以任何取值都完整覆盖 -120..119 的地图。
# 之后各阶段只缩直径、不挪圈心：479 → 239 → 149 → 99 → 39 → 5（全为奇数）
execute store result score size_x safe_zone run random value -60..60
execute store result score size_z safe_zone run random value -60..60
# 先把上一局残留的圈心全部清掉：否则会有多个同名标记，
# sort=nearest 只会挪动其中一个，物资撒点(spreadplayers)就会以旧标记为中心
# 圈心标记必须在场地内、且落在会被 forceload 的区块里：
# 旧写法 summon ... ~ ~ ~ 用的是调用者位置，而开局阶段调用者还站在主世界大厅，
# 结果标记被扔进 pubb:arena 的 (-361,92,-307)——场地外、平时不加载，
# 于是 zone/tick 的「标记在不在」判断恒假（进度条不动）、loot/summon_point 也召唤不出物资点。
# 顺手清掉那一格遗留的孤儿标记（先 forceload 才看得见）。
execute in pubb:arena run forceload add -368 -320 -352 -296
execute in pubb:arena run kill @e[type=armor_stand,tag=zonez_centre]
execute in pubb:arena run kill @e[type=armor_stand,tag=care_package_marker]
execute in pubb:arena run forceload remove -368 -320 -352 -296
execute in pubb:arena run summon armor_stand -1 150 -1 {Tags:["zonez_centre"],Invisible:true,NoGravity:true,Marker:true,Invulnerable:true,CustomName:{"text":"zonez_centre"}}
# 圈心坐标交给 zselectcentre 处理（那里会真的 tp 标记 + 设定边界中心）
function pubb:zone/select_centre
tellraw @a {"text":"[dbg] zsetup 执行完毕","color":"dark_gray"}

# 进度条上限：必须在 bossbar add 之后设置
execute store result bossbar phase_bar1 max run scoreboard players get phase1_time safe_zone
execute store result bossbar phase_bar2 max run scoreboard players get phase2_time safe_zone
execute store result bossbar phase_bar3 max run scoreboard players get phase3_time safe_zone
execute store result bossbar phase_bar4 max run scoreboard players get phase4_time safe_zone
execute store result bossbar phase_barpre max run scoreboard players get phasepre_time safe_zone
