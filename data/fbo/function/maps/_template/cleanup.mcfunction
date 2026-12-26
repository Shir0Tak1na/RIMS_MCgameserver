# 地图模板（ID 999 占位）：可选的清理钩子，终局 cleanup 或管理员 stop 时调用（玩家已被送回，仍在 fbo:arena）。
# 用于清除本图召唤的自定义实体、恢复特殊方块等；通用物品/弹射物、白羊毛、区块票据由核心统一清理。
# 不登记到 map/cleanup 标签时不会执行。
execute unless score #map fbo_tmp matches 999 run return 0
return 0
