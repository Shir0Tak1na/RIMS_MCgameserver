# 每 tick 由 rims:tick 在 minecraft:overworld 调用
scoreboard players enable @a rims_layout_cmd
execute as @a[scores={rims_layout_cmd=1..}] at @s run function rims:layout/dispatch
scoreboard players set @a[scores={rims_layout_cmd=1..}] rims_layout_cmd 0
scoreboard players set @a[scores={rims_layout_cmd=..-1}] rims_layout_cmd 0
# 禁止丢出或遗留任何布局预览物品
kill @e[type=minecraft:item,distance=0..,nbt={Item:{components:{"minecraft:custom_data":{rims_layout_item:1b}}}}]
# 若编辑中的玩家意外离开主世界，自动取消编辑并还原原背包
execute as @a[tag=rims_layout_editing] at @s unless dimension minecraft:overworld run function rims:layout/cancel_silent
