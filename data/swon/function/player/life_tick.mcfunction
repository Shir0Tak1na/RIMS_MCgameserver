# 生存时间：每秒一次，给还活着、并且在场地里的参赛者 +1（结算播报用）
execute as @a[tag=swon_alive] at @s if dimension swon:arena run scoreboard players add @s swon_life 1
