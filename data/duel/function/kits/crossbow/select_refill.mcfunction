# Duel 手装首发后的选箭：优先延续本发实际手装的弹种；只有该种库存不足时才回退到其它仍有库存的箭种。
# 输入：@s duel_bolt_sel（refill_main 从主手跟踪值 duel_bolt 拷入，refill_off 从副手跟踪值 duel_bolt_off 拷入）。
# 输出：#type rims_ammo = -1 无箭 / 0 普通 / 1 瞬间伤害 I / 2 瞬间伤害 II / 3 光灵；#ar rims_ammo = 本次消耗的箭数（1..31）。
scoreboard players set #type rims_ammo -1
scoreboard players set #ar rims_ammo 0

# 1) 先按本发手装弹种（@s duel_bolt_sel）消耗同种箭矢 31 支
execute if score @s duel_bolt_sel matches 0 store result score #ar rims_ammo run clear @s minecraft:arrow 31
execute if score @s duel_bolt_sel matches 0 if score #ar rims_ammo matches 1.. run scoreboard players set #type rims_ammo 0
execute if score @s duel_bolt_sel matches 1 store result score #ar rims_ammo run clear @s minecraft:tipped_arrow[minecraft:potion_contents={potion:"minecraft:harming"}] 31
execute if score @s duel_bolt_sel matches 1 if score #ar rims_ammo matches 1.. run scoreboard players set #type rims_ammo 1
execute if score @s duel_bolt_sel matches 2 store result score #ar rims_ammo run clear @s minecraft:tipped_arrow[minecraft:potion_contents={potion:"minecraft:strong_harming"}] 31
execute if score @s duel_bolt_sel matches 2 if score #ar rims_ammo matches 1.. run scoreboard players set #type rims_ammo 2
execute if score @s duel_bolt_sel matches 3 store result score #ar rims_ammo run clear @s minecraft:spectral_arrow 31
execute if score @s duel_bolt_sel matches 3 if score #ar rims_ammo matches 1.. run scoreboard players set #type rims_ammo 3

# 2) 本发弹种已用尽：回退顺序 强效伤害 → 伤害 → 光灵 → 普通，尽量不浪费尚存的特殊箭
execute if score #type rims_ammo matches -1 store result score #ar rims_ammo run clear @s minecraft:tipped_arrow[minecraft:potion_contents={potion:"minecraft:strong_harming"}] 31
execute if score #type rims_ammo matches -1 if score #ar rims_ammo matches 1.. run scoreboard players set #type rims_ammo 2
execute if score #type rims_ammo matches -1 store result score #ar rims_ammo run clear @s minecraft:tipped_arrow[minecraft:potion_contents={potion:"minecraft:harming"}] 31
execute if score #type rims_ammo matches -1 if score #ar rims_ammo matches 1.. run scoreboard players set #type rims_ammo 1
execute if score #type rims_ammo matches -1 store result score #ar rims_ammo run clear @s minecraft:spectral_arrow 31
execute if score #type rims_ammo matches -1 if score #ar rims_ammo matches 1.. run scoreboard players set #type rims_ammo 3
execute if score #type rims_ammo matches -1 store result score #ar rims_ammo run clear @s minecraft:arrow 31
execute if score #type rims_ammo matches -1 if score #ar rims_ammo matches 1.. run scoreboard players set #type rims_ammo 0
