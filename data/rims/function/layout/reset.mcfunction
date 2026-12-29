# 重置当前正在编辑套件的自定义布局为默认顺序，并刷新手上的预览物品
execute unless entity @s[tag=rims_layout_editing] run tellraw @s {"text":"[布局] 请先进入某个模式的编辑模式再恢复默认。","color":"gray"}
execute unless entity @s[tag=rims_layout_editing] run return 0
function rims:layout/ensure_uid
data remove storage rims:layout work.kit
data remove storage rims:layout work.kit_label
function rims:layout/_load_active with storage rims:layout work
execute unless data storage rims:layout work.kit run return 0
function rims:layout/_clear_saved with storage rims:layout work
function rims:layout/clear_editable
function rims:layout/_load_preview with storage rims:layout work
playsound minecraft:ui.button.click master @s ~ ~ ~ 0.8 0.9
tellraw @s [{"text":"[布局] ","color":"gold","bold":true},{"text":"已将 ","color":"yellow"},{"nbt":"work.kit_label","storage":"rims:layout","color":"aqua","bold":true},{"text":" 恢复为默认物品栏顺序。可继续微调，或点击 ","color":"yellow"},{"text":"[取消]","color":"red","bold":true,"click_event":{"action":"run_command","command":"/trigger rims_layout_cmd set 92"}},{"text":" 退出编辑并还原原背包。","color":"yellow"}]
