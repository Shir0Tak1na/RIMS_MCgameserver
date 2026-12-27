# 向 RIMS UI 侧栏所有权服务释放色盲派对侧栏（幂等，不越权）。
data modify storage rims:ui req set value {owner:"colorparty"}
function rims:ui/sidebar/release with storage rims:ui req
