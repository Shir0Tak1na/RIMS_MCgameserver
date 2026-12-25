# deathCount 变化时依次处理：免死（时不我待）→ 击杀播报 → 尸体箱
# 播报必须在 death_box 之前：death_box 结尾会把 rims_death_last 同步成 rims_death，之后条件就不再成立
execute if score state rims_game matches 3..7 as @a[tag=alive,distance=0..] unless score @s rims_death = @s rims_death_last at @s run function pubb:artifact/not_today
execute if score state rims_game matches 3..7 as @a[tag=alive,distance=0..] unless score @s rims_death = @s rims_death_last at @s run function pubb:killfeed/report
execute if score state rims_game matches 3..7 as @a[tag=alive,distance=0..] unless score @s rims_death = @s rims_death_last run function pubb:death/restore_pos
execute if score state rims_game matches 3..7 as @a[tag=alive,distance=0..] unless score @s rims_death = @s rims_death_last at @s run function pubb:death/box
