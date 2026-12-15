# （macro，参数 = trace:data ctx，里面要有 slot）@s = 攻击者：读主手武器上的伤害类附魔
# 只报名字与等级、不折算数值：附魔增伤不在 attack_damage 属性里，硬套公式会和版本脱节
# 读法：Inventory[{Slot:<手持槽>}] —— 26.3 还有 SelectedItemSlot，槽位由 side_atk 预先写进 ctx.slot
data remove storage trace:data ctx.ench1
data remove storage trace:data ctx.ench2
data remove storage trace:data ctx.ench3
scoreboard players set #en1 trace_vals 0
scoreboard players set #en2 trace_vals 0
scoreboard players set #en3 trace_vals 0
# 锋利 → ench1
scoreboard players set #el trace_vals 0
$execute store result score #el trace_vals run data get entity @s Inventory[{Slot:$(slot)b}].components."minecraft:enchantments".levels."minecraft:sharpness"
# 组件也可能以「直接映射」形式存（sharpness），上一条读不到就再试一次
$execute if score #el trace_vals matches ..0 run execute store result score #el trace_vals run data get entity @s Inventory[{Slot:$(slot)b}].components."minecraft:enchantments"."minecraft:sharpness"
execute if score #el trace_vals matches 1 run data modify storage trace:data ctx.ench1 set value "锋利 I"
execute if score #el trace_vals matches 2 run data modify storage trace:data ctx.ench1 set value "锋利 II"
execute if score #el trace_vals matches 3 run data modify storage trace:data ctx.ench1 set value "锋利 III"
execute if score #el trace_vals matches 4 run data modify storage trace:data ctx.ench1 set value "锋利 IV"
execute if score #el trace_vals matches 5.. run data modify storage trace:data ctx.ench1 set value "锋利 V"
# 亡灵杀手 → ench2
scoreboard players set #el trace_vals 0
$execute store result score #el trace_vals run data get entity @s Inventory[{Slot:$(slot)b}].components."minecraft:enchantments".levels."minecraft:smite"
# 组件也可能以「直接映射」形式存（smite），上一条读不到就再试一次
$execute if score #el trace_vals matches ..0 run execute store result score #el trace_vals run data get entity @s Inventory[{Slot:$(slot)b}].components."minecraft:enchantments"."minecraft:smite"
execute if score #el trace_vals matches 1 run data modify storage trace:data ctx.ench2 set value "亡灵杀手 I"
execute if score #el trace_vals matches 2 run data modify storage trace:data ctx.ench2 set value "亡灵杀手 II"
execute if score #el trace_vals matches 3 run data modify storage trace:data ctx.ench2 set value "亡灵杀手 III"
execute if score #el trace_vals matches 4 run data modify storage trace:data ctx.ench2 set value "亡灵杀手 IV"
execute if score #el trace_vals matches 5.. run data modify storage trace:data ctx.ench2 set value "亡灵杀手 V"
# 节肢杀手 → ench3
scoreboard players set #el trace_vals 0
$execute store result score #el trace_vals run data get entity @s Inventory[{Slot:$(slot)b}].components."minecraft:enchantments".levels."minecraft:bane_of_arthropods"
# 组件也可能以「直接映射」形式存（bane_of_arthropods），上一条读不到就再试一次
$execute if score #el trace_vals matches ..0 run execute store result score #el trace_vals run data get entity @s Inventory[{Slot:$(slot)b}].components."minecraft:enchantments"."minecraft:bane_of_arthropods"
execute if score #el trace_vals matches 1 run data modify storage trace:data ctx.ench3 set value "节肢杀手 I"
execute if score #el trace_vals matches 2 run data modify storage trace:data ctx.ench3 set value "节肢杀手 II"
execute if score #el trace_vals matches 3 run data modify storage trace:data ctx.ench3 set value "节肢杀手 III"
execute if score #el trace_vals matches 4 run data modify storage trace:data ctx.ench3 set value "节肢杀手 IV"
execute if score #el trace_vals matches 5.. run data modify storage trace:data ctx.ench3 set value "节肢杀手 V"
# 有没有附魔项，用分数记一下；展示层按这个分数决定那一行出不出
execute if data storage trace:data ctx.ench1 run scoreboard players set #en1 trace_vals 1
execute if data storage trace:data ctx.ench2 run scoreboard players set #en2 trace_vals 1
execute if data storage trace:data ctx.ench3 run scoreboard players set #en3 trace_vals 1
