# 以越出天坑围墙或当前地图允许高度的存活参赛者为 @s：按当前地图 spawn 钩子拉回。
title @s title {"text":"已返回天坑","color":"red","bold":true}
title @s subtitle {"text":"不能离开对局场地","color":"gray"}
execute in pit:arena run function #pit:map/spawn
