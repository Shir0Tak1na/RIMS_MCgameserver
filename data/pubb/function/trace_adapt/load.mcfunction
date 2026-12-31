# PUBB 对 trace 的适配：告诉通用层去哪读伤害类型、自制武器叫什么、飘字与播报复用谁
# 由 pubb:load 调（rims:load → trace:load/trace:cfg → pubb:load → 这里覆盖默认值）
data modify storage trace:data cfg.cause set value {cause_store:"pubb:kf",cause_path:"cause"}
data modify storage trace:data cfg.hook_weapon set value "pubb:trace_adapt/weapon"
data modify storage trace:data cfg.hook_float set value "pubb:trace_adapt/float"
data modify storage trace:data cfg.hook_kill set value "pubb:trace_adapt/kill"
