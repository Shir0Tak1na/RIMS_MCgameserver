# 入场钩子：build 已建立会话并激活服务；只把玩家调用者送入天坑。
# 控制台/命令方块调用时不传送，仅完成开局。
execute if entity @s[type=minecraft:player] run function pit:player/enter
