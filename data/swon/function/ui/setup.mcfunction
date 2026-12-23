# 进度条 + 侧栏（侧栏只列「正在生效的灾害」）
bossbar remove swon:phase
bossbar add swon:phase {"text":"天弃之子","color":"dark_aqua","bold":true}
bossbar set swon:phase color white
bossbar set swon:phase style progress
bossbar set swon:phase players @a
bossbar set swon:phase visible true
scoreboard objectives add swon_hud dummy "天弃之子"
scoreboard objectives setdisplay sidebar swon_hud
data modify storage swon:ui titles set value []
data modify storage swon:ui shown set value []
scoreboard players set #title_on swon_tmp 0
scoreboard players set #ui_a swon_tmp 0
scoreboard players set #ab_index swon_tmp -1
scoreboard players set #ab_clock swon_tmp 0
scoreboard players set #event_running swon_tmp 0
