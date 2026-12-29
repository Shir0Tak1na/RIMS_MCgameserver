clear @s
function rims:layout/ensure_uid
data modify storage rims:layout work.kit set value "bridge"
data modify storage rims:layout work.key set value "wool"
data modify storage rims:layout work.def set value "hotbar.0"
data modify storage rims:layout work.item set value "minecraft:red_wool"
data modify storage rims:layout work.count set value 64
function rims:layout/place_item
function bridge:kit/common
# 皮革甲按队伍染色：红 #FF2D00 = 16723200（dyed_color 用 RGB 整数；也可写 "#FF2D00"）
item replace entity @s armor.head with minecraft:leather_helmet[minecraft:dyed_color=16723200]
item replace entity @s armor.chest with minecraft:leather_chestplate[minecraft:dyed_color=16723200]
item replace entity @s armor.legs with minecraft:leather_leggings[minecraft:dyed_color=16723200]
item replace entity @s armor.feet with minecraft:leather_boots[minecraft:dyed_color=16723200]
# 冷却归零：下一 tick 由 kit/arrow_tick 按阶梯（箭越多补得越快）定档
scoreboard players set @s br_arrow 0
scoreboard players set @s br_arrows 3
