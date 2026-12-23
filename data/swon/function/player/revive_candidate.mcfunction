tag @s remove swon_alive
tag @s remove swon_eliminated
tag @s add swon_necro_pending
tag @s add swon_participant
tag @s add trace_on
scoreboard players set @s swon_deaths 0
gamemode survival @s
function swon:player/reset_state
# 死过一次会把 swon_hurt 置 1；不重清的话同时场上有兴奋剂时返场即被判「已受伤」只吃缓慢 II
scoreboard players reset @s swon_hurt
scoreboard players reset @s swon_hit
scoreboard players reset @s swon_att
tag @s remove swon_hit_recv
scoreboard players set @s swon_ab_cd 0
# 返场后血量/吸收与死亡前快照不同：立刻刷新 trace 快照，免得换心链接首击差值为负/0
function trace:flush
execute in swon:arena positioned 119.5 319 119.5 positioned over motion_blocking_no_leaves run tp @s ~ ~1 ~
effect give @s minecraft:resistance 4 3 true
tellraw @a [{"selector":"@s","color":"dark_purple"},{"text":" 获得死灵契约返场机会；击杀一名幸存者即可替代其位置。","color":"light_purple"}]
