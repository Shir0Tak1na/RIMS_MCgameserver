data modify storage swon:runtime plan.entries set value []
execute if score cfg_mode swon_cfg matches 1 run function swon:disaster/plan/standard
execute if score cfg_mode swon_cfg matches 2 run function swon:disaster/plan/competitive
execute if score cfg_mode swon_cfg matches 3 run function swon:disaster/plan/arcade
execute if data storage swon:runtime manual.entries[0] run function swon:disaster/plan/manual_override
# 标准模式必须有主刑；街机模式允许三个独立抽签都落空，竞技模式按自身间隔和附加刑数量运行。
execute if score cfg_mode swon_cfg matches 1 unless data storage swon:runtime plan.entries[0] run function swon:disaster/plan/choose_main_phase
function swon:disaster/plan/compat
function swon:disaster/phase/forecast
# 夜间刷怪类主刑从白天起步，由 transition_tick 在 10 秒转场内逐步加速至黑夜
execute if data storage swon:runtime plan.entries[{id:"main/zombie_tide"}] in swon:arena run time set day
execute if data storage swon:runtime plan.entries[{id:"main/necro_fest"}] in swon:arena run time set day
