# 建图失败统一收尾：提示原因、调用活动地图可选 cleanup、清残留非玩家实体并释放本场区块；不进入对局状态。
tellraw @a [{"text":"[天坑] ","color":"gold","bold":true},{"text":"地图 ","color":"red"},{"score":{"name":"#map","objective":"pit_tmp"},"color":"yellow"},{"text":" 建场失败：未注册、未报告成功或建造函数出错；本局已中止，本次未进入对局。请检查地图标签与主机日志 logs/latest.log。","color":"red"}]
execute in pit:arena run function #pit:map/cleanup
execute in pit:arena run kill @e[type=!minecraft:player,distance=0..]
execute in pit:arena run forceload remove -64 -64 63 63
