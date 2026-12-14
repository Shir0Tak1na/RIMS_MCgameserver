# ============================================================
# 清空游戏区域：x -120..119   z -120..119   y -64..320
# 只清"玩家留下的东西"和本数据包刷出来的箱子，不碰地图方块。
# 要改区域，需要同时改 pubb:reset/box 和 pubb:reset/area 里的 x=-120,y=-64,z=-120,dx=240,dy=384,dz=240 这一串
# ============================================================

# 1) 先清箱子和空投（要趁标记还在）
function pubb:loot/clear
execute in pubb:arena run execute if entity @e[type=armor_stand,tag=care_package_marker,limit=1] run function pubb:loot/reset

# 1.5) 收掉还在空中的跳伞（收回鞘翅、清标记）
function pubb:drop/stop

# 2) 复位安全区（会顺带撤边界、删自己的中心标记）
# 无条件复位：以前只在"圈心存在"时才重置，圈心丢了边界就永远留在小圈
function pubb:zone/reset

# 3) 清掉区域内玩家留下的实体
function pubb:reset/box

