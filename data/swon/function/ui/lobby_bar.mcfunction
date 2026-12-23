# 大厅专用进度条：只做「报名中」这一种显示，报名期间每秒由 lobby/tick 直接刷
# 条本身由 ui/setup 创建；这里只改 max/value/名字/players/visible，避免每秒 remove/add 闪
# 同时压住已结束的 PUBB 大厅可能残留的报名条；活跃 PUBB 会在 swon:lobby 入口被拦截
bossbar set phase_barwait visible false
bossbar set swon:phase color blue
bossbar set swon:phase style progress
bossbar set swon:phase players @a
bossbar set swon:phase visible true
scoreboard players operation #bar_lobby_max swon_tmp = cfg_lobby swon_cfg
scoreboard players operation #bar_lobby_max swon_tmp *= #20 swon_tmp
execute if score #bar_lobby_max swon_tmp matches ..0 run scoreboard players set #bar_lobby_max swon_tmp 20
scoreboard players operation #bar_lobby_value swon_tmp = #lobby_timer swon_tmp
execute if score #bar_lobby_value swon_tmp matches ..-1 run scoreboard players set #bar_lobby_value swon_tmp 0
execute if score #bar_lobby_value swon_tmp > #bar_lobby_max swon_tmp run scoreboard players operation #bar_lobby_value swon_tmp = #bar_lobby_max swon_tmp
execute store result bossbar swon:phase max run scoreboard players get #bar_lobby_max swon_tmp
execute store result bossbar swon:phase value run scoreboard players get #bar_lobby_value swon_tmp
bossbar set swon:phase name {"text":"报名中 · 剩余 ","color":"aqua","extra":[{"score":{"name":"#lobby_sec","objective":"swon_tmp"}},{"text":" 秒 · 已报名 ","color":"gray"},{"score":{"name":"#lobby_n","objective":"swon_tmp"}},{"text":" 人","color":"gray"}]}
