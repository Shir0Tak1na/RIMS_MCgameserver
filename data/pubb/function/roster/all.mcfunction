# 旧路径/直开模式兼容：没有预先指定 pubb_roster 时，全体生存/冒险玩家都是候选参赛者
tag @a remove pubb_roster
execute as @a[gamemode=survival] run tag @s add pubb_roster
execute as @a[gamemode=adventure] run tag @s add pubb_roster
