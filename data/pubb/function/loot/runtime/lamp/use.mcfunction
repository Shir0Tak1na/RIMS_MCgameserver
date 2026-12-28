advancement revoke @s only pubb:loot_runtime/consumed_lamp
execute unless items entity @s container.* #minecraft:head_armor unless items entity @s armor.* #minecraft:head_armor unless items entity @s weapon.offhand #minecraft:head_armor run loot give @s loot pubb:loot_runtime/lamp/iron_helmet
execute unless items entity @s container.* #minecraft:chest_armor unless items entity @s armor.* #minecraft:chest_armor unless items entity @s weapon.offhand #minecraft:chest_armor run loot give @s loot pubb:loot_runtime/lamp/iron_chestplate
execute unless items entity @s container.* #minecraft:leg_armor unless items entity @s armor.* #minecraft:leg_armor unless items entity @s weapon.offhand #minecraft:leg_armor run loot give @s loot pubb:loot_runtime/lamp/iron_leggings
execute unless items entity @s container.* #minecraft:foot_armor unless items entity @s armor.* #minecraft:foot_armor unless items entity @s weapon.offhand #minecraft:foot_armor run loot give @s loot pubb:loot_runtime/lamp/iron_boots
execute unless items entity @s container.* #minecraft:axes unless items entity @s armor.* #minecraft:axes unless items entity @s weapon.offhand #minecraft:axes run loot give @s loot pubb:loot_runtime/lamp/iron_axe
execute unless items entity @s container.* #minecraft:shovels unless items entity @s armor.* #minecraft:shovels unless items entity @s weapon.offhand #minecraft:shovels run loot give @s loot pubb:loot_runtime/lamp/iron_shovel
execute unless items entity @s container.* #minecraft:pickaxes unless items entity @s armor.* #minecraft:pickaxes unless items entity @s weapon.offhand #minecraft:pickaxes run loot give @s loot pubb:loot_runtime/lamp/iron_pickaxe
execute unless items entity @s container.* #pubb:loot_runtime/weapon unless items entity @s armor.* #pubb:loot_runtime/weapon unless items entity @s weapon.offhand #pubb:loot_runtime/weapon run loot give @s loot pubb:loot_runtime/lamp/iron_sword
scoreboard players set #lamp_has_tactic rims_loot_rt 0
function pubb:loot/runtime/lamp/checkheld
execute if score #lamp_has_tactic rims_loot_rt matches 0 run loot give @s loot pubb:offer/legendary/tactic
