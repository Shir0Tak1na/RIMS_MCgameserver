# 向 RIMS UI 侧栏所有权服务申请 FBO 得分侧栏（幂等）。
data modify storage rims:ui req set value {owner:"fbo",obj:"fbo_score"}
function rims:ui/sidebar/acquire with storage rims:ui req
