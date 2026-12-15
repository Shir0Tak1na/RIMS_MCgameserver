# 配置默认值。rims:load 在玩法 load 之前调一次，玩法 load 里再覆盖：
#   cfg.cause      {cause_store:"<storage id>", cause_path:"<路径>"}  伤害类型文案抄哪儿
#   cfg.hook_weapon "<函数 id>"   可选：自制武器名（通用表认不出时用）
#   cfg.hook_float  "<函数 id>"   可选：飘字（玩法自己的伤害数字）
#   cfg.hook_kill   "<函数 id>"   可选：淘汰公示（默认给通用块）
# 每次 reload 都会重置成默认，所以玩法必须重写 —— 这样换玩法不会串配置。
# 顺序：rims:load 先调 trace:load / trace:cfg，再调各玩法的 load（PUBB 是 pubb:load → pubb:trace_adapt/load）。
# 新玩法如果 load 挂在 minecraft:tags/function/load.json 上（比 rims:load 早），要另加一个
# <ns>:trace_adapt/load 由 rims:load 调，否则这边的默认值会把你刚写的配置覆盖掉。
data modify storage trace:data cfg.cause set value {cause_store:"trace:data",cause_path:"cause"}
data modify storage trace:data cause set value "未知"
data remove storage trace:data cfg.hook_weapon
data remove storage trace:data cfg.hook_float
data remove storage trace:data cfg.hook_kill
