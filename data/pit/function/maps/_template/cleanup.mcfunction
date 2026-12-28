# 可选：终局/中止时由核心在 pit:arena 内调用；清掉本地图 summon 的实体或还原本地图临时改动。
# 地图方块本体无需清理，下一局建场前 wipe 会统一清空。
execute unless score #map pit_tmp matches 999 run return 0
