# 生效标题队列：每次弹一条，间隔 40 tick，避免几条同时抢时间
execute unless data storage swon:ui titles[0] run scoreboard players set #title_on swon_tmp 0
execute unless data storage swon:ui titles[0] run return 0
data modify storage swon:ui cur set from storage swon:ui titles[0]
data remove storage swon:ui titles[0]
function swon:ui/title_show
schedule function swon:ui/title_pump 40t
