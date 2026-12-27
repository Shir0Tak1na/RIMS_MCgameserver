# 向 RIMS UI 侧栏所有权服务申请 PUBB 状态侧栏（幂等）。
data modify storage rims:ui req set value {owner:"pubb",obj:"rims_hud"}
function rims:ui/sidebar/acquire with storage rims:ui req
