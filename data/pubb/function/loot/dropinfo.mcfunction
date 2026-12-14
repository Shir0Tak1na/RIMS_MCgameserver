# 空投入口：先停掉上一次还在排队的计时链，避免连续调用时两条链同时跑（计时速度翻倍）
# 互斥：上一箱还没收完（cp_busy=1）就不重投，否则上一箱的 awarenotice 归零会走 pubb:loot/reset 删掉 drop_info，
# 把这箱的兜底链一起清掉，出现「只播报、箱子不落地」
execute if score cp_busy drop_info matches 1 run return 0
schedule clear pubb:loot/awarenotice
schedule clear pubb:loot/carepackage/drop
schedule clear pubb:loot/carepackage/ensure
schedule clear pubb:loot/carepackage/glow
schedule clear pubb:loot/carepackage/glow_end
schedule clear pubb:loot/glow_firework_repeat
# 清掉上一箱留下的标记/发光（否则每次空投都会多一个 care_package_marker，sort=nearest 可能定位到旧点）
execute in pubb:arena run kill @e[type=armor_stand,tag=care_package_marker]
execute in pubb:arena run kill @e[tag=cp_glow]
execute in pubb:arena run kill @e[type=falling_block,tag=carepackage]

# 总数据储存计分板由 rims:load 统一创建（这里不再 add/remove，避免侧边栏被顶掉或检查本身失败）
# 不要用 `scoreboard players reset *`：它会把 #objdrop 标记一起清掉，
# 之后 pubb:loot/reset 会误判"计分板不存在"提前 return，cp_busy 永远停在 1、之后再也投不出空投。
# 下面所有键都会重新赋值，逐个覆盖即可。
scoreboard players set #objdrop drop_info 1

# 常量
scoreboard players set #100 drop_info 100
scoreboard players set #70 drop_info 70

# 计时与基准值
scoreboard players set warn_time drop_info 600
# cp_busy：本次空投进行中（由 carepackagedrop 置 1，reset 置 0）
scoreboard players set cp_busy drop_info 1
# cp_placed：本次空投是否已经成功放下箱子（放置成功置 1，兜底只认这个标记，防止被挖后补出第二个箱子）
scoreboard players set cp_placed drop_info 0
# 落点方块坐标：positionselected 会在吸附地表后写入真实值，箱子/光柱/烟花都以它为准
scoreboard players set drop_y drop_info 100
scoreboard players set bx drop_info 9999
scoreboard players set by drop_info 100
scoreboard players set bz drop_info 9999
scoreboard players set v_x drop_info 0
scoreboard players set v_z drop_info 0

# 允许的落点半径：当前安全区半径的 70%（内接正方形，保证落点一定还在圈内）
scoreboard players set lim drop_info 40
execute if score size_r safe_zone matches 1.. run scoreboard players operation lim drop_info = size_r safe_zone
execute if score size_r safe_zone matches 1.. run scoreboard players operation lim drop_info *= cfg_air_r rims_cfg
execute if score size_r safe_zone matches 1.. run scoreboard players operation lim drop_info /= #100 drop_info

# 随机偏移：取 -100..100 再按 lim/100 缩放，天然不会越界，不需要反复重摇
execute store result score v_x drop_info run random value -100..100
execute store result score v_z drop_info run random value -100..100
scoreboard players operation v_x drop_info *= lim drop_info
scoreboard players operation v_x drop_info /= #100 drop_info
scoreboard players operation v_z drop_info *= lim drop_info
scoreboard players operation v_z drop_info /= #100 drop_info

# 落点 = 安全区中心 + 偏移（没跑过 pubb:zone/setup 时退化为原点附近，不会报错崩流程）
scoreboard players set o_x drop_info 0
scoreboard players set o_z drop_info 0
scoreboard players operation o_x drop_info = size_x safe_zone
scoreboard players operation o_z drop_info = size_z safe_zone
scoreboard players operation o_x drop_info += v_x drop_info
scoreboard players operation o_z drop_info += v_z drop_info

#确认位置
function pubb:loot/positionselected
