# 标记被清掉（比如中途 reset）时整个流程直接跳过，避免空转和误报
execute in pubb:arena run execute if entity @e[type=armor_stand,tag=care_package_marker,limit=1] run tellraw @a {"text": "开始投放关切物资箱。","color": "#fe5533"}
execute in pubb:arena run execute if entity @e[type=armor_stand,tag=care_package_marker,limit=1] run tellraw @a {"text": "Care package is generated!","color": "#fe5533"}
# 标记不在了：把 busy 归零，否则 cp_busy 永远停在 1，之后每次 dropinfo 都会被第 4 行直接挡掉
execute in pubb:arena run execute unless entity @e[type=armor_stand,tag=care_package_marker,limit=1] run scoreboard players set cp_busy drop_info 0
execute in pubb:arena run execute unless entity @e[type=armor_stand,tag=care_package_marker,limit=1] run return 0

# 红色队伍：实体的发光轮廓会跟随队伍颜色
team add cp_red
team modify cp_red color red

# 不再用 falling_block：落在半砖/不完整方块上会变成掉落物；改为贴地后直接 setblock

# 保持「进行一次空投」的状态标记（dropinfo 在入口处置 1，由 pubb:loot/reset 归 0）
scoreboard players set cp_busy drop_info 1
# 1 tick 后把标记贴地并直接放置空投箱
execute in pubb:arena run execute if entity @e[type=armor_stand,tag=care_package_marker,limit=1] run schedule function pubb:loot/carepackage/place_at 1t

#箱子落地后持续的烟花提醒
execute in pubb:arena run execute if entity @e[type=armor_stand,tag=care_package_marker,limit=1] run function pubb:loot/awarenotice

# 8 秒后：兜底放置 + 落地后的红色发光标记
schedule function pubb:loot/carepackage/ensure 160t
schedule function pubb:loot/carepackage/glow 160t
# 30 秒后收掉发光标记
schedule function pubb:loot/carepackage/glow_end 600t
