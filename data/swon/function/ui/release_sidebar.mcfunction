# 向 RIMS UI 侧栏所有权服务释放天弃之子侧栏（幂等，不越权）。
data modify storage rims:ui req set value {owner:"swon"}
function rims:ui/sidebar/release with storage rims:ui req
