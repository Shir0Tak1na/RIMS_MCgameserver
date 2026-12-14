function pubb:loot/stand
# 标记没生成（被中途 reset 清掉）就直接放弃，不要把箱子放到 (0,100,0) 这种默认坐标
execute in pubb:arena run execute unless entity @e[type=armor_stand,tag=care_package_marker,limit=1] run scoreboard players set cp_busy drop_info 0
execute in pubb:arena run execute unless entity @e[type=armor_stand,tag=care_package_marker,limit=1] run return 0
# 落点强制夹在地图范围内：x/z ∈ [-120, 119]
execute if score o_x drop_info matches ..-120 run scoreboard players set o_x drop_info -120
execute if score o_x drop_info matches 119.. run scoreboard players set o_x drop_info 119
execute if score o_z drop_info matches ..-120 run scoreboard players set o_z drop_info -120
execute if score o_z drop_info matches 119.. run scoreboard players set o_z drop_info 119
execute in pubb:arena run execute store result entity @e[type=armor_stand,tag=care_package_marker,limit=1,sort=nearest] Pos[0] double 1 run scoreboard players get o_x drop_info
execute in pubb:arena run execute store result entity @e[type=armor_stand,tag=care_package_marker,limit=1,sort=nearest] Pos[1] double 1 run scoreboard players get drop_y drop_info
execute in pubb:arena run execute store result entity @e[type=armor_stand,tag=care_package_marker,limit=1,sort=nearest] Pos[2] double 1 run scoreboard players get o_z drop_info
# 直接改 Pos 不会刷新实体的区块归属，tp 一下让标记真的出现在落点
execute as @e[type=armor_stand,tag=care_package_marker,limit=1,sort=nearest] at @s run tp @s ~ ~ ~
# 先把标记送到落点列正上方（y=100），再让 spreadplayers 落到该列最高实心方块顶上，
# 这样不会因为落点在水里/高处模块里而把箱子埋掉
execute store result storage pubb:loot_snap x int 1 run scoreboard players get o_x drop_info
execute store result storage pubb:loot_snap z int 1 run scoreboard players get o_z drop_info
function pubb:loot/snap_to_ground with storage pubb:loot_snap
# 注意：marker=true 的盔甲架没有碰撞箱，落地 y 可能带误差，所以下面把最终整数方块坐标单独存一份，
# 之后放箱子/放光柱/放烟花全部用这份坐标，保证三者永远对齐
# 用 align xyz 把标记落到整数方块坐标（直接读 Pos 再转分是"向零取整"，负数会偏 1 格）
execute as @e[type=armor_stand,tag=care_package_marker,limit=1,sort=nearest] at @s align xyz run tp @s ~ ~ ~
execute in pubb:arena run execute store result score bx drop_info run data get entity @e[type=armor_stand,tag=care_package_marker,limit=1] Pos[0]
execute in pubb:arena run execute store result score bz drop_info run data get entity @e[type=armor_stand,tag=care_package_marker,limit=1] Pos[2]
execute in pubb:arena run execute store result score by drop_info run data get entity @e[type=armor_stand,tag=care_package_marker,limit=1] Pos[1]
# 标记可能落在地表上方半格/一格：bx/bz 取整后就是箱子的方块坐标
execute in pubb:arena run execute store result entity @e[type=armor_stand,tag=care_package_marker,limit=1,sort=nearest] Pos[0] double 1 run scoreboard players get bx drop_info
execute in pubb:arena run execute store result entity @e[type=armor_stand,tag=care_package_marker,limit=1,sort=nearest] Pos[2] double 1 run scoreboard players get bz drop_info
execute as @e[type=armor_stand,tag=care_package_marker,limit=1,sort=nearest] at @s run tp @s ~ ~ ~
execute store result score drop_y drop_info run scoreboard players get by drop_info
tellraw @a {"text": "空投补给位置已经选定.","color": "green"}
tellraw @a {"text": "The Care Package Position has been selected.","color": "green"}
tellraw @a {"text": "[空投] 落点：","color":"#fe5533","bold":true,"extra":[{"score":{"name":"bx","objective":"drop_info"}},{"text":", "},{"score":{"name":"by","objective":"drop_info"}},{"text":", "},{"score":{"name":"bz","objective":"drop_info"}},{"text":"  （方块坐标，箱子/光柱同点）","color":"gray","bold":false}]}
#储存位置后执行下一步
schedule function pubb:loot/carepackage/drop 3s
