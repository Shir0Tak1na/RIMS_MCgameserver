execute unless entity @s[tag=rims_layout_editing] run tellraw @s {"text":"[布局] 你当前未处于物品栏编辑模式。","color":"gray"}
execute unless entity @s[tag=rims_layout_editing] run return 0
function rims:layout/cancel_silent
playsound minecraft:ui.button.click master @s ~ ~ ~ 0.8 0.8
tellraw @s {"text":"[布局] 已退出自定义物品栏并恢复原背包。","color":"gray"}
