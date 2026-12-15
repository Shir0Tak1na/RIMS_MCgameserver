# 战桥对 trace 的适配：伤害类型文案、编号来源；不配 hook_kill（战桥没有淘汰，死了 3 秒复活）
# 也不配 hook_float：飘字那套 text_display 绑在 pubb:arena 里，战桥不共用
# 注意：bridge:load 早于 rims:load，所以这个函数由 rims:load 在 trace:cfg 之后调（见 rims:load）
# 另外每局开局（game/go）还会再调一次 —— 两个玩法共用一份 cfg，最后开的那局说了算
data modify storage trace:data cfg.cause set value {cause_store:"bridge:trace",cause_path:"cause"}
data modify storage bridge:trace cause set value "伤害"
