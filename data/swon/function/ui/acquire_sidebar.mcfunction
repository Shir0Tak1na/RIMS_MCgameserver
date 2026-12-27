# 向 RIMS UI 侧栏所有权服务申请天弃之子侧栏（幂等）。
data modify storage rims:ui req set value {owner:"swon",obj:"swon_hud"}
function rims:ui/sidebar/acquire with storage rims:ui req
