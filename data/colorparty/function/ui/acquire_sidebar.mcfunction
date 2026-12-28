# 向 RIMS UI 侧栏所有权服务申请色盲派对侧栏（幂等）。
data modify storage rims:ui req set value {owner:"colorparty",obj:"cp_hud"}
function rims:ui/sidebar/acquire with storage rims:ui req
