execute unless score #solo swon_tmp matches 1 run return 0
scoreboard players add #solo_clock swon_tmp 1
execute if score #solo_clock swon_tmp matches 20.. run scoreboard players set #solo_clock swon_tmp 0
execute if score #solo_clock swon_tmp matches 0 run scoreboard players add #solo_elapsed swon_tmp 1
execute if score #solo_clock swon_tmp matches 0 as @a[tag=swon_alive,scores={swon_ab_cd=0}] run title @s actionbar [{"text":"存活时间：","color":"yellow"},{"score":{"name":"#solo_elapsed","objective":"swon_tmp"},"color":"gold"},{"text":" 秒","color":"yellow"}]
