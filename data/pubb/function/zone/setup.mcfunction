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
execute if score #p1_air safe_zone matches ..679 run scoreboard players set #p1_air safe_zone 680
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
execute if score #p2_air safe_zone matches ..679 run scoreboard players set #p2_air safe_zone 680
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
execute if score #p3_air safe_zone matches ..679 run scoreboard players set #p3_air safe_zone 680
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
execute if score #p4_air safe_zone matches ..679 run scoreboard players set #p4_air safe_zone 680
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

# size_x/size_z/size_r 是由 zone/area/sync_legacy 从权威 current 派生的兼容镜像，不再手工赋值。


#这里是标识计分板信息，用于debug
scoreboard players display name phase1_time safe_zone {"text":"Phase1 Time","color":"green"}
scoreboard players display name phase2_time safe_zone {"text":"Phase2 Time","color":"yellow"}
scoreboard players display name phase3_time safe_zone {"text":"Phase3 Time","color":"gold"}
scoreboard players display name phase4_time safe_zone {"text":"Phase4 Time","color":"red"}
scoreboard players display name phase0_time safe_zone {"text":"Phase0 Time","color":"white","bold":true}

# 世界边界不在这里设：建图和准备区都在边界外，提前设会让那些区块被暂停刷新
# 真正的边界由 pubb:zone/border_start 在入场（准备阶段开始）时启用

# 新毒圈：先初始化权威区域（初始中心 c∈[-120,119] 均匀抽取，边长481，档位1），
# 立即前向规划下一圈（203）。旧 armor_stand 圈心不再创建；旧局残留由 reset 清理。
execute in pubb:arena run kill @e[type=armor_stand,tag=care_package_marker]
function pubb:zone/area/init

# 进度条上限：必须在 bossbar add 之后设置
execute store result bossbar phase_bar1 max run scoreboard players get phase1_time safe_zone
execute store result bossbar phase_bar2 max run scoreboard players get phase2_time safe_zone
execute store result bossbar phase_bar3 max run scoreboard players get phase3_time safe_zone
execute store result bossbar phase_bar4 max run scoreboard players get phase4_time safe_zone
execute store result bossbar phase_barpre max run scoreboard players get phasepre_time safe_zone
