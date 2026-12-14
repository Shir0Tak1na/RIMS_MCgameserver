# 调试用：把自己传送到空投标记（原来这条缺目标，一直是报错的）
execute in pubb:arena run execute if entity @e[type=armor_stand,tag=care_package_marker,limit=1] run tp @s @e[type=armor_stand,tag=care_package_marker,limit=1,sort=nearest]
