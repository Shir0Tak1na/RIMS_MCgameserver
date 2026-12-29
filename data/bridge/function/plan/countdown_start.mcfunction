# 倒计时开始（rims:plan 的 countdown_start 钩子）：mode 1 报名播报；mode 2 保留旧大厅提示
execute if score plan_mode rims_plan matches 2 run tellraw @a {"text":"[战桥] 场地已就绪，大厅等待开始，倒计时结束后入场。","color":"aqua"}
execute if score plan_mode rims_plan matches 1 run function bridge:signup/limits
execute if score plan_mode rims_plan matches 1 run function rims:signup/announce
execute if score plan_mode rims_plan matches 1 run tellraw @a [{"text":"[战桥] ","color":"gold","bold":true},{"text":"候场期间可点击 ","color":"gray"},{"text":"[自定义战桥物品栏]","color":"light_purple","bold":true,"click_event":{"action":"run_command","command":"/trigger rims_layout_cmd set 10"},"hover_event":{"action":"show_text","value":"在主世界直接拖动调整战桥套件顺序"}},{"text":" 调整开局装备槽位。","color":"gray"}]
