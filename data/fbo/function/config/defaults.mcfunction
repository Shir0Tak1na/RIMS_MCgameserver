# 只补 FBO 自己缺失的配置；已有值不覆盖。管理员用 scoreboard players set <键> fbo_cfg <值> 修改。
# 键名：min_players（1..8）、max_players（2..8）、arrow_interval（10..1200 tick，默认100，约5秒）、pearl_interval（100..7200 tick，默认200，约10秒）、
# refill_interval（200..72000 tick，默认1200）、mode（0=to_death，1=to_top，2=random，默认0）、
# top_duration（10..3600 秒，默认180）、top_score_window（20..1200 tick，默认200，击落归因窗口）。
# map（当前仅启用 1=mapgen，范围1..999；0=classic49 已停用；发车前解析，未注册时回退1并提示）。
# 一次性迁移：旧版默认 40 tick（2 秒）改为新默认 100 tick（5 秒）；只迁移仍为旧默认 40 的值，不覆盖其他自定义值。
execute unless score #arrow_default_100 fbo_meta matches 1 if score arrow_interval fbo_cfg matches 40 run scoreboard players set arrow_interval fbo_cfg 100
scoreboard players set #arrow_default_100 fbo_meta 1
# 当前版本只使用 MapGen 随机抽取：旧存档遗留的 0（classic49）或越界值统一回到 1=mapgen。
scoreboard players add map fbo_cfg 0
execute unless score map fbo_cfg matches 1..999 run scoreboard players set map fbo_cfg 1
scoreboard players add min_players fbo_cfg 0
execute unless score min_players fbo_cfg matches 1..8 run scoreboard players set min_players fbo_cfg 2
scoreboard players add max_players fbo_cfg 0
execute unless score max_players fbo_cfg matches 2..8 run scoreboard players set max_players fbo_cfg 8
scoreboard players add arrow_interval fbo_cfg 0
execute unless score arrow_interval fbo_cfg matches 10..1200 run scoreboard players set arrow_interval fbo_cfg 100
scoreboard players add pearl_interval fbo_cfg 0
execute unless score pearl_interval fbo_cfg matches 100..7200 run scoreboard players set pearl_interval fbo_cfg 200
scoreboard players add refill_interval fbo_cfg 0
execute unless score refill_interval fbo_cfg matches 200..72000 run scoreboard players set refill_interval fbo_cfg 1200
scoreboard players add mode fbo_cfg 0
execute unless score mode fbo_cfg matches 0..2 run scoreboard players set mode fbo_cfg 0
scoreboard players add top_duration fbo_cfg 0
execute unless score top_duration fbo_cfg matches 10..3600 run scoreboard players set top_duration fbo_cfg 180
scoreboard players add top_score_window fbo_cfg 0
execute unless score top_score_window fbo_cfg matches 20..1200 run scoreboard players set top_score_window fbo_cfg 200
