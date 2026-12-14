# 空投落点吸附：$(x) $(z) 是随机落点，先送到柱顶 y=320，再从最上层往下找露天地表
# 由 positionselected 调用；扫描是递归的，同一 tick 内完成
$execute in pubb:arena run tp @e[type=armor_stand,tag=care_package_marker,limit=1,sort=nearest] $(x) 320 $(z)
execute in pubb:arena run scoreboard players set @e[type=armor_stand,tag=care_package_marker,limit=1,sort=nearest] cp_scan 0
execute in pubb:arena run execute as @e[type=armor_stand,tag=care_package_marker,limit=1,sort=nearest] run function pubb:loot/carepackage/scan
