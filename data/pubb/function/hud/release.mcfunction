# 向 RIMS UI 侧栏所有权服务释放 PUBB 状态侧栏（幂等，不越权）。
data modify storage rims:ui req set value {owner:"pubb"}
function rims:ui/sidebar/release with storage rims:ui req
