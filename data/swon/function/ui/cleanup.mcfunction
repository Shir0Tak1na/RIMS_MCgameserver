# 退出界面：撤条、清标题队列、撤侧栏条目，侧栏还给 PUBB 的 rims_hud
bossbar remove swon:phase
schedule clear swon:ui/title_pump
scoreboard players set #title_on swon_tmp 0
data modify storage swon:ui titles set value []
function swon:ui/hud_reset
data modify storage swon:ui shown set value []
scoreboard players reset 无灾害 swon_hud
scoreboard objectives setdisplay sidebar rims_hud
