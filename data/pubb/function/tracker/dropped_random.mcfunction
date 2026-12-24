execute if data entity @s Item.components."minecraft:lodestone_tracker".target run data modify entity @s Item.components."minecraft:lodestone_tracker" set value {tracked:false}
execute unless data entity @s Item.components."minecraft:lodestone_tracker" run data modify entity @s Item.components."minecraft:lodestone_tracker" set value {tracked:false}
