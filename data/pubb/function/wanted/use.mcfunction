advancement revoke @s only pubb:player/use_wanted
execute in pubb:arena run effect give @a[tag=alive] minecraft:glowing 5 0 true
execute in pubb:arena run title @a[tag=alive] actionbar {"text":"通缉令：全部存活玩家发光 5 秒","color":"#ff5555","bold":true}
