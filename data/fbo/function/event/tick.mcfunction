# FBO 扩展钩子：对局中每 tick 调用（在 fbo:arena 上下文）。
# 地图接口：只有当前地图的 tick 函数会执行（由各图用 #map 守卫）；无注册则为空操作。
function #fbo:map/tick
return 0
