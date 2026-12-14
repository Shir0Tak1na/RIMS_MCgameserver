# 宏：把圈心标记真的挪到 $(x), $(z)，Y 保持不变
# 直接 data modify entity Pos 只改 NBT，不刷新实体位置，后面 at @s 还会读旧坐标
$execute in pubb:arena run tp @s $(x) ~ $(z)
