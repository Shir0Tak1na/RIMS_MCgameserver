# 把一名红队玩家完整移交给蓝队（同一次 as 内原子完成，不会出现双标签）
execute as @a[tag=br_red,limit=1] run function bridge:game/set_blue
