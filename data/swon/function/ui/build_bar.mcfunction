# 建图等待：一条满格黄条，提示正在生成场地图
bossbar set swon:phase players @a
bossbar set swon:phase visible true
bossbar set swon:phase color yellow
bossbar set swon:phase style progress
bossbar set swon:phase max 1
bossbar set swon:phase value 1
bossbar set swon:phase name {"text":"正在生成场地图…","color":"yellow","bold":true}
