# @s = 受害者：护甲 / 韧性 / 抗性 / 吸收，以及按原版公式推出来的护甲减伤
# 全部读游戏里的实时数值，不做「凭材质猜护甲」那种近似
scoreboard players set #arm trace_vals 0
execute store result score #arm trace_vals run attribute @s minecraft:armor get 1000
scoreboard players set #tou trace_vals 0
execute store result score #tou trace_vals run attribute @s minecraft:armor_toughness get 1000
scoreboard players set #abs trace_vals 0
execute store result score #abs trace_vals run data get entity @s AbsorptionAmount 1000
# 抗性提升：每级减 20%
scoreboard players set #reslv trace_vals -1
execute if data entity @s active_effects[{id:"minecraft:resistance"}] store result score #reslv trace_vals run data get entity @s active_effects[{id:"minecraft:resistance"}].amplifier
scoreboard players add #reslv trace_vals 1
execute if score #reslv trace_vals matches ..0 run scoreboard players set #reslv trace_vals 0
scoreboard players set #resc trace_vals 0
scoreboard players operation #resc trace_vals = #reslv trace_vals
scoreboard players operation #resc trace_vals *= #c200 trace_vals
scoreboard players set #fr trace_vals 1000
scoreboard players operation #fr trace_vals -= #resc trace_vals
execute if score #fr trace_vals matches ..0 run scoreboard players set #fr trace_vals 0
# 护甲减伤（原版公式）：red = min(20, max(a/5, a − 4d/(8+t)))
# a/t 是点数，d 是护甲前的伤害；这里统一 ×1000 做整数运算
scoreboard players operation #redpts trace_vals = #arm trace_vals
scoreboard players operation #redpts trace_vals /= #c5 trace_vals
scoreboard players operation #tmp trace_vals = #tou trace_vals
scoreboard players operation #tmp trace_vals += #c8000 trace_vals
# 4d/(8+t) 换算成「千分之一点」要再乘 1000：4·D/(8000+T) 是点数，×1000 才是毫点
scoreboard players operation #tmp2 trace_vals = #eff trace_vals
scoreboard players operation #tmp2 trace_vals *= #c4000 trace_vals
scoreboard players operation #tmp2 trace_vals /= #tmp trace_vals
scoreboard players operation #tmp trace_vals = #arm trace_vals
scoreboard players operation #tmp trace_vals -= #tmp2 trace_vals
execute if score #tmp trace_vals > #redpts trace_vals run scoreboard players operation #redpts trace_vals = #tmp trace_vals
execute if score #redpts trace_vals > #c20000 trace_vals run scoreboard players set #redpts trace_vals 20000
execute if score #redpts trace_vals matches ..0 run scoreboard players set #redpts trace_vals 0
# 减免比例：red/25；×1000 之后正好就是「百分比 ×10」（423 = 42.3%）
scoreboard players operation #red trace_vals = #redpts trace_vals
scoreboard players operation #red trace_vals /= #c25 trace_vals
scoreboard players set #fa trace_vals 1000
scoreboard players operation #fa trace_vals -= #red trace_vals
# 抗性文案
data modify storage trace:data ctx.rs set value "无"
execute if score #reslv trace_vals matches 1 run data modify storage trace:data ctx.rs set value "I"
execute if score #reslv trace_vals matches 2 run data modify storage trace:data ctx.rs set value "II"
execute if score #reslv trace_vals matches 3 run data modify storage trace:data ctx.rs set value "III"
execute if score #reslv trace_vals matches 4 run data modify storage trace:data ctx.rs set value "IV"
execute if score #reslv trace_vals matches 5.. run data modify storage trace:data ctx.rs set value "V"
