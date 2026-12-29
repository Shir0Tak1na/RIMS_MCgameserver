# Duel 专用：副手手装首发射出后，按副手独立跟踪值 duel_bolt_off 的弹种补满整匣（最多 31 发）并保留药效/光灵。
scoreboard players operation @s duel_bolt_sel = @s duel_bolt_off
function duel:kits/crossbow/select_refill
execute if score #type rims_ammo matches 0..3 run scoreboard players operation @s duel_bolt_off = #type rims_ammo
execute if score #type rims_ammo matches 0..3 run scoreboard players operation @s rims_ammo = #ar rims_ammo
execute if score #type rims_ammo matches 0..3 run function duel:kits/crossbow/magazine_off
execute if score #type rims_ammo matches 0 run title @s actionbar {"text":"诸葛连弩：装填 ","color":"#9fd8ff","extra":[{"score":{"name":"@s","objective":"rims_ammo"}},{"text":" / 32（普通箭）"}]}
execute if score #type rims_ammo matches 1 run title @s actionbar {"text":"诸葛连弩：装填 ","color":"#d98cff","extra":[{"score":{"name":"@s","objective":"rims_ammo"}},{"text":" / 32（瞬间伤害 I 药箭）"}]}
execute if score #type rims_ammo matches 2 run title @s actionbar {"text":"诸葛连弩：装填 ","color":"#ff66cc","extra":[{"score":{"name":"@s","objective":"rims_ammo"}},{"text":" / 32（瞬间伤害 II 药箭）"}]}
execute if score #type rims_ammo matches 3 run title @s actionbar {"text":"诸葛连弩：装填 ","color":"#f1ff52","extra":[{"score":{"name":"@s","objective":"rims_ammo"}},{"text":" / 32（光灵箭）"}]}
execute if score #type rims_ammo matches -1 run scoreboard players set @s rims_ammo 0
execute if score #type rims_ammo matches -1 run scoreboard players set @s duel_bolt_off 0
execute if score #type rims_ammo matches -1 run loot replace entity @s weapon.offhand loot pubb:item/repeater_crossbow/empty
execute if score #type rims_ammo matches -1 run function pubb:item/repeater_crossbow/empty
