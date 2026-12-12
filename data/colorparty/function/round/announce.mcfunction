title @a subtitle {"text":"站到目标颜色上","color":"gray"}
execute if score #target cp_tmp matches 1 run title @a title {"text":"白色","color":"#F9FFFE","bold":true}
execute if score #target cp_tmp matches 1 run bossbar set colorparty:round color white
execute if score #target cp_tmp matches 1 run execute as @a[tag=cp_alive] run item replace entity @s hotbar.4 with minecraft:white_concrete
execute if score #target cp_tmp matches 2 run title @a title {"text":"淡灰色","color":"#9D9D97","bold":true}
execute if score #target cp_tmp matches 2 run bossbar set colorparty:round color white
execute if score #target cp_tmp matches 2 run execute as @a[tag=cp_alive] run item replace entity @s hotbar.4 with minecraft:light_gray_concrete
execute if score #target cp_tmp matches 3 run title @a title {"text":"灰色","color":"#474F52","bold":true}
execute if score #target cp_tmp matches 3 run bossbar set colorparty:round color white
execute if score #target cp_tmp matches 3 run execute as @a[tag=cp_alive] run item replace entity @s hotbar.4 with minecraft:gray_concrete
execute if score #target cp_tmp matches 4 run title @a title {"text":"黑色","color":"#1D1D21","bold":true}
execute if score #target cp_tmp matches 4 run bossbar set colorparty:round color white
execute if score #target cp_tmp matches 4 run execute as @a[tag=cp_alive] run item replace entity @s hotbar.4 with minecraft:black_concrete
execute if score #target cp_tmp matches 5 run title @a title {"text":"棕色","color":"#835432","bold":true}
execute if score #target cp_tmp matches 5 run bossbar set colorparty:round color yellow
execute if score #target cp_tmp matches 5 run execute as @a[tag=cp_alive] run item replace entity @s hotbar.4 with minecraft:brown_concrete
execute if score #target cp_tmp matches 6 run title @a title {"text":"红色","color":"#B02E26","bold":true}
execute if score #target cp_tmp matches 6 run bossbar set colorparty:round color red
execute if score #target cp_tmp matches 6 run execute as @a[tag=cp_alive] run item replace entity @s hotbar.4 with minecraft:red_concrete
execute if score #target cp_tmp matches 7 run title @a title {"text":"橙色","color":"#F9801D","bold":true}
execute if score #target cp_tmp matches 7 run bossbar set colorparty:round color yellow
execute if score #target cp_tmp matches 7 run execute as @a[tag=cp_alive] run item replace entity @s hotbar.4 with minecraft:orange_concrete
execute if score #target cp_tmp matches 8 run title @a title {"text":"黄色","color":"#FED83D","bold":true}
execute if score #target cp_tmp matches 8 run bossbar set colorparty:round color yellow
execute if score #target cp_tmp matches 8 run execute as @a[tag=cp_alive] run item replace entity @s hotbar.4 with minecraft:yellow_concrete
execute if score #target cp_tmp matches 9 run title @a title {"text":"黄绿色","color":"#80C71F","bold":true}
execute if score #target cp_tmp matches 9 run bossbar set colorparty:round color green
execute if score #target cp_tmp matches 9 run execute as @a[tag=cp_alive] run item replace entity @s hotbar.4 with minecraft:lime_concrete
execute if score #target cp_tmp matches 10 run title @a title {"text":"绿色","color":"#5E7C16","bold":true}
execute if score #target cp_tmp matches 10 run bossbar set colorparty:round color green
execute if score #target cp_tmp matches 10 run execute as @a[tag=cp_alive] run item replace entity @s hotbar.4 with minecraft:green_concrete
execute if score #target cp_tmp matches 11 run title @a title {"text":"青色","color":"#169C9C","bold":true}
execute if score #target cp_tmp matches 11 run bossbar set colorparty:round color blue
execute if score #target cp_tmp matches 11 run execute as @a[tag=cp_alive] run item replace entity @s hotbar.4 with minecraft:cyan_concrete
execute if score #target cp_tmp matches 12 run title @a title {"text":"淡蓝色","color":"#3AB3DA","bold":true}
execute if score #target cp_tmp matches 12 run bossbar set colorparty:round color blue
execute if score #target cp_tmp matches 12 run execute as @a[tag=cp_alive] run item replace entity @s hotbar.4 with minecraft:light_blue_concrete
execute if score #target cp_tmp matches 13 run title @a title {"text":"蓝色","color":"#3C44AA","bold":true}
execute if score #target cp_tmp matches 13 run bossbar set colorparty:round color blue
execute if score #target cp_tmp matches 13 run execute as @a[tag=cp_alive] run item replace entity @s hotbar.4 with minecraft:blue_concrete
execute if score #target cp_tmp matches 14 run title @a title {"text":"紫色","color":"#8932B8","bold":true}
execute if score #target cp_tmp matches 14 run bossbar set colorparty:round color purple
execute if score #target cp_tmp matches 14 run execute as @a[tag=cp_alive] run item replace entity @s hotbar.4 with minecraft:purple_concrete
execute if score #target cp_tmp matches 15 run title @a title {"text":"品红色","color":"#C74EBD","bold":true}
execute if score #target cp_tmp matches 15 run bossbar set colorparty:round color pink
execute if score #target cp_tmp matches 15 run execute as @a[tag=cp_alive] run item replace entity @s hotbar.4 with minecraft:magenta_concrete
execute if score #target cp_tmp matches 16 run title @a title {"text":"粉色","color":"#F38BAA","bold":true}
execute if score #target cp_tmp matches 16 run bossbar set colorparty:round color pink
execute if score #target cp_tmp matches 16 run execute as @a[tag=cp_alive] run item replace entity @s hotbar.4 with minecraft:pink_concrete
tellraw @a {"text":"[色盲派对] 第 ","color":"aqua","extra":[{"score":{"name":"round","objective":"cp_round"}},{"text":" 回合，注意目标颜色！"}]}
