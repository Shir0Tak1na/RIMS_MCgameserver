# 直开（mode 2）入场钩子：build 已建立会话并激活服务；只把玩家调用者送入天坑。
execute if entity @s[type=minecraft:player] run function pit:player/enter
