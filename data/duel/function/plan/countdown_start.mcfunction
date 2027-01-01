# rims:plan countdown_start 钩子（非宏）：使用统一报名广播（Duel 分支显示正常单挑位/观战位人数与模式选择入口）。
function duel:signup/limits
function rims:signup/announce
# 保留自定义物品栏入口：报名期间玩家可从聊天按钮调整各模式装备槽位顺序。
tellraw @a [{"text":"[Duel] ","color":"gold","bold":true},{"text":"[自定义物品栏]","color":"light_purple","bold":true,"click_event":{"action":"run_command","command":"/trigger rims_layout_cmd set 1"},"hover_event":{"action":"show_text","value":"在主世界自定义 Duel / 战桥 装备槽位顺序"}},{"text":"  调整各模式开局装备槽位。","color":"gray"}]
