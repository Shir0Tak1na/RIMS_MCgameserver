# 战桥对 trace 的适配：伤害类型文案、编号来源；不配 hook_kill（战桥没有淘汰，死了 3 秒复活）
# 也不配 hook_float：飘字那套 text_display 绑在 pubb:arena 里，战桥不共用
# 注意：cfg 是全服共享的一份，"不配" 必须显式 remove —— 否则会继承上一个玩法（PUBB）的钩子：
#   淘汰公示会变成 PUBB 版、飘字会调 pubb:damage/show、武器名会走 pubb:trace_adapt/weapon。
# 另外每局开局（game/go）还会再调一次 —— 两个玩法共用一份 cfg，最后开的那局说了算
data modify storage trace:data cfg.cause set value {cause_store:"bridge:trace",cause_path:"cause"}
data remove storage trace:data cfg.hook_kill
data remove storage trace:data cfg.hook_float
data remove storage trace:data cfg.hook_weapon
data modify storage bridge:trace cause set value "伤害"
