clear @s
give @s minecraft:red_wool 64
loot give @s loot bridge:kit/sword
# 弓带冲击 I（走战利品表，与木剑的击退同一种写法）
loot give @s loot bridge:kit/bow
give @s minecraft:arrow 3
give @s minecraft:shears
give @s minecraft:bread 4
give @s minecraft:golden_apple 1
# 皮革甲按队伍染色：红 #FF2D00 = 16723200（dyed_color 用 RGB 整数；也可写 "#FF2D00"）
item replace entity @s armor.head with minecraft:leather_helmet[minecraft:dyed_color=16723200]
item replace entity @s armor.chest with minecraft:leather_chestplate[minecraft:dyed_color=16723200]
item replace entity @s armor.legs with minecraft:leather_leggings[minecraft:dyed_color=16723200]
item replace entity @s armor.feet with minecraft:leather_boots[minecraft:dyed_color=16723200]
# 冷却归零：下一 tick 由 kit/arrow_tick 按阶梯（箭越多补得越快）定档
scoreboard players set @s br_arrow 0
scoreboard players set @s br_arrows 3
