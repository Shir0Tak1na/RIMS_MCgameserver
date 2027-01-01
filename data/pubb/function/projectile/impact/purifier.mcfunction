# Purify: harmless area cleanse with visible, audible impact feedback.
playsound minecraft:entity.generic.explode master @a ~ ~ ~ 1.2 1.5
playsound minecraft:item.totem.use master @a ~ ~ ~ 1.2 1.6
effect clear @a[distance=..6,tag=alive,gamemode=survival]
execute as @e[type=!minecraft:player,distance=..6] if data entity @s active_effects run effect clear @s
title @a[distance=..12,gamemode=!spectator] actionbar {"text":"净化冲击 · 范围效果已清除","color":"aqua"}
