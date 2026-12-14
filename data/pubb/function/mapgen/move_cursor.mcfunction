# 宏：把 mapgen 游标真的挪到 $(x), $(z)（Y 固定 0，挖洞用的是绝对 Y）
# 直接 data modify entity Pos 只改 NBT，at @s 仍会读旧坐标，挖洞就会挖到原点去
$execute in pubb:arena run tp @s $(x) 0 $(z)
