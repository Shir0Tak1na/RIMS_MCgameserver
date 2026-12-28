# 向 RIMS UI 侧栏所有权服务申请天坑击杀榜；本玩法不硬编码侧栏目标。
data modify storage rims:ui req set value {owner:"pit",obj:"pit_rank"}
function rims:ui/sidebar/acquire with storage rims:ui req
