execute as @a if items entity @s container.* *[minecraft:custom_data~{rims_mix:1}] run function pubb:loot/runtime/mix/scan
execute as @a if items entity @s armor.* *[minecraft:custom_data~{rims_mix:1}] run function pubb:loot/runtime/mix/scan
execute as @a if items entity @s weapon.offhand *[minecraft:custom_data~{rims_mix:1}] run function pubb:loot/runtime/mix/scan
execute as @a[tag=rims_loot_open_scan] at @s run function pubb:loot/runtime/container/flush
