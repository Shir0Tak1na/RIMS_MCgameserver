# 以越出天坑围墙的存活参赛者为 @s：拉回坑底并重新随机落点。
title @s title {"text":"已返回天坑","color":"red","bold":true}
title @s subtitle {"text":"不能离开对局场地","color":"gray"}
execute in pit:arena run tp @s 0 -9 0
execute in pit:arena run spreadplayers 0 0 4 18 false @s
execute in pit:arena run spawnpoint @s 0 -9 0
