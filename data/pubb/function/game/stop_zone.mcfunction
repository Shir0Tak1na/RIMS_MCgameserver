# 停掉 zonez 的整条计时链（不动画面），用于比赛结束时
# 不这么做的话，冠军产生后缩圈还会继续跑满四个阶段，边界一直缩、聊天一直刷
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
# 新毒圈引擎：停止缩圈/伤害/显示并清除本局玩家暴露数据
function pubb:zone/stop
# 比赛结束：停掉终局空投链与轰炸状态
schedule clear pubb:final/drop
schedule clear pubb:final/tick
schedule clear pubb:final/air_step
schedule clear pubb:loot/awarenotice
# 比赛结束：一并停掉物资/空投的延迟链，避免结算后继续刷箱子、烟花和光圈
schedule clear pubb:drop/launch
schedule clear pubb:loot/summon_point
schedule clear pubb:loot/place_all
schedule clear pubb:loot/settle
schedule clear pubb:loot/ensure
schedule clear pubb:loot/glow_end
schedule clear pubb:loot/glow_firework_repeat
schedule clear pubb:loot/scan_tick
schedule clear pubb:loot/carepackage/drop
schedule clear pubb:loot/carepackage/place_at
schedule clear pubb:loot/carepackage/ensure
schedule clear pubb:loot/carepackage/glow
schedule clear pubb:loot/carepackage/glow_end
execute in pubb:arena run kill @e[type=armor_stand,tag=care_package_marker]
execute in pubb:arena run kill @e[type=armor_stand,tag=cp_glow]
execute in pubb:arena run kill @e[type=falling_block,tag=carepackage]
scoreboard players set cp_busy drop_info 0
scoreboard players set cp_placed drop_info 0
execute in pubb:arena run kill @e[type=minecraft:text_display,tag=rims_dmg]
execute in pubb:arena run kill @e[type=minecraft:wither_skull,tag=rims_final_skull]
execute in pubb:arena run kill @e[type=minecraft:wither_skull,tag=rims_final_black_skull]
scoreboard players set #bomb_state safe_zone 0
# 比赛已经结束，先关掉边界伤害，避免结算画面里还一直掉血
execute in pubb:arena run worldborder damage amount 0
# 兼容旧存档中途升级：先把仍在对局标签里的玩家纳入 pubb_participant，避免清到未参赛路人
tag @a[tag=alive] add pubb_participant
tag @a[tag=eliminated] add pubb_participant
tag @a[tag=skydiving] add pubb_participant
execute as @a[tag=pubb_participant] run attribute @s minecraft:scale modifier remove rims:mushroom_scale
scoreboard players set @a[tag=pubb_participant] mushroom_expire 0
bossbar set phase_barpre visible false
bossbar set phase_bar0 visible false
bossbar set phase_bar1 visible false
bossbar set phase_bar2 visible false
bossbar set phase_bar3 visible false
bossbar set phase_bar4 visible false
bossbar set phase_bare visible false
