# 清空游戏区域内的非玩家实体（开局/中止时调用）
# 保留地图装饰：盔甲架、展示框、发光展示框、画
# 掉落物、船、矿车、TNT、箭、生物等全部清除
# 先给陷阱走正常回收：移除 BossBar / owner tag，再让通用 kill 清掉剩余实体
execute in pubb:arena as @e[type=minecraft:marker,tag=rims_trap] run function pubb:trap/cleanup/triggered
execute in pubb:arena run kill @e[x=-120,y=-64,z=-120,dx=240,dy=385,dz=240,type=!player,type=!armor_stand,type=!item_frame,type=!glow_item_frame,type=!painting]
