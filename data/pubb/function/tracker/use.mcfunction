advancement revoke @s only pubb:player/use_tracker
# 仅在非创造模式且触发的旧版指针不含 use_remainder（且非 pending 占位体）时记录槽位，避免新版指针/创造模式在 1 tick 内换手或丢弃时被兜底逻辑复制
scoreboard players set @s tracker_slot -1
execute unless entity @s[gamemode=creative] if items entity @s weapon.mainhand minecraft:recovery_compass[minecraft:custom_data~{rims_tracker:true}] unless items entity @s weapon.mainhand minecraft:recovery_compass[minecraft:custom_data~{rims_tracker_pending:true}] unless items entity @s weapon.mainhand minecraft:recovery_compass[minecraft:use_remainder] store result score @s tracker_slot run data get entity @s SelectedItemSlot
execute unless entity @s[gamemode=creative] if score @s tracker_slot matches -1 if items entity @s weapon.offhand minecraft:recovery_compass[minecraft:custom_data~{rims_tracker:true}] unless items entity @s weapon.offhand minecraft:recovery_compass[minecraft:custom_data~{rims_tracker_pending:true}] unless items entity @s weapon.offhand minecraft:recovery_compass[minecraft:use_remainder] run scoreboard players set @s tracker_slot 100
tag @s add rims_tracker_self
scoreboard players set #tracker_found rims_game 0
execute at @s if entity @a[limit=1,sort=nearest,distance=0..,tag=!rims_tracker_self,tag=!eliminated,gamemode=!spectator,gamemode=!creative] run function pubb:tracker/use_aim
execute if score #tracker_found rims_game matches 1 run scoreboard players set @s tracker_state 1
execute if score #tracker_found rims_game matches 0 run scoreboard players set @s tracker_state 2
execute at @s if score #tracker_found rims_game matches 1 run title @s actionbar {"text":"","extra":[{"text":"追踪：","color":"gray"},{"selector":"@a[limit=1,sort=nearest,distance=0..,tag=!rims_tracker_self,tag=!eliminated,gamemode=!spectator,gamemode=!creative]","color":"#7fd4ff"},{"text":"  ≈ ","color":"gray"},{"score":{"name":"#dist","objective":"rims_game"}},{"text":" 格","color":"yellow"}]}
execute if score #tracker_found rims_game matches 0 run title @s actionbar {"text":"未发现其他玩家","color":"gray"}
tag @s remove rims_tracker_self
