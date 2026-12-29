# 进入或切换某套件的物品栏布局编辑模式（调用前需设置 work.kit 与 work.kit_label）
execute store result score #ok rims_layout run function rims:layout/can_edit
execute unless score #ok rims_layout matches 1 run return 0
function rims:layout/ensure_uid
execute unless entity @s[tag=rims_layout_editing] run function rims:layout/backup_save
tag @s add rims_layout_editing
function rims:layout/_set_active with storage rims:layout work
function rims:layout/clear_editable
function rims:layout/_load_preview with storage rims:layout work
playsound minecraft:ui.button.click master @s ~ ~ ~ 0.8 1.2
tellraw @s [{"text":"[布局] ","color":"gold","bold":true},{"text":"已进入 ","color":"green"},{"nbt":"work.kit_label","storage":"rims:layout","color":"aqua","bold":true},{"text":" 物品栏编辑模式（原背包已安全备份）。","color":"green"}]
tellraw @s [{"text":"[布局] ","color":"gold","bold":true},{"text":"自由拖动快捷栏 / 背包 / 副手物品后点击：","color":"gray"},{"text":"[保存布局]","color":"green","bold":true,"click_event":{"action":"run_command","command":"/trigger rims_layout_cmd set 90"},"hover_event":{"action":"show_text","value":"保存当前摆放顺序并恢复原背包"}},{"text":"  ","color":"gray"},{"text":"[恢复默认]","color":"yellow","bold":true,"click_event":{"action":"run_command","command":"/trigger rims_layout_cmd set 91"},"hover_event":{"action":"show_text","value":"清除自定义布局并恢复默认顺序"}},{"text":"  ","color":"gray"},{"text":"[取消]","color":"red","bold":true,"click_event":{"action":"run_command","command":"/trigger rims_layout_cmd set 92"},"hover_event":{"action":"show_text","value":"不保存直接退出并恢复原背包"}}]
