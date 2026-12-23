# 实际受到伤害时立即提示，并在 60 tick 内不被持续灾害轮播覆盖
$title @s actionbar [{"text":"受到伤害 · ","color":"red"},{"text":"$(name)","color":"gold"},{"text":" ","color":"gray"},{"text":"$(lvl)","color":"gray"}]
scoreboard players set @s swon_ab_cd 60
