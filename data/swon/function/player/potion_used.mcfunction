advancement revoke @s only swon:player/used_potion
execute if dimension swon:arena if score #state swon_state matches 1..4 if data storage swon:runtime active[{id:"main/drought"}] run scoreboard players set @s swon_drought 100
execute if dimension swon:arena if score #state swon_state matches 1..4 if data storage swon:runtime active[{id:"main/drought"}] run tag @s add swon_drought_immune
