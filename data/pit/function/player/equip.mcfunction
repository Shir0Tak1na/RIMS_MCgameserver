# 每次入场/复活补发整套基础装备；全部从战利品表发放，避免在命令里重复写附魔组件。
# 武器进入背包；盾牌直接进副手，四件护甲直接穿到各自盔甲槽，保留战利品表中的不可破坏与附魔组件。
loot give @s loot pit:kit/loadout
loot replace entity @s weapon.offhand loot pit:kit/shield
loot replace entity @s armor.head loot pit:kit/armor/helmet
loot replace entity @s armor.chest loot pit:kit/armor/chestplate
loot replace entity @s armor.legs loot pit:kit/armor/leggings
loot replace entity @s armor.feet loot pit:kit/armor/boots
give @s minecraft:arrow 32
