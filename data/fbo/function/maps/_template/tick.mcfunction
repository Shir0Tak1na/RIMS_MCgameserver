# 地图模板（ID 999 占位）：可选的逐 tick 钩子，发车后由 event/tick 调用（在 fbo:arena 内，无固定 @s）。
# 不需要每 tick 逻辑时，不要把这个文件登记到 map/tick 标签即可（文件留着也无害）。
# 如需处理玩家，自己写 execute as @a[...]；不要直接依赖 @s。
execute unless score #map fbo_tmp matches 999 run return 0
return 0
