# 只有开局 prepare_wait=1：先等全员落地，再进入 10 秒预备倒计时
execute if score #prepare_wait swon_tmp matches 1 run function swon:phase/prepare_tick
execute if score #prepare_wait swon_tmp matches 1 run return 0
# 尸潮 / 死灵节利用转场从白天加速入夜：day 1000 → midnight 18000 需 +17000 时
# 按 cfg_transition×20 tick 均摊（旧写死 85/tick 只在 10 秒转场时刚好）；生效时仍会精确校准到午夜
scoreboard players set #night_total swon_tmp 17000
scoreboard players operation #night_ticks swon_tmp = cfg_transition swon_cfg
scoreboard players operation #night_ticks swon_tmp *= #20 swon_tmp
scoreboard players operation #night_total swon_tmp /= #night_ticks swon_tmp
execute store result storage swon:runtime night.step int 1 run scoreboard players get #night_total swon_tmp
execute if data storage swon:runtime plan.entries[{id:"main/zombie_tide"}] run function swon:phase/night_add with storage swon:runtime night
execute if data storage swon:runtime plan.entries[{id:"main/necro_fest"}] run function swon:phase/night_add with storage swon:runtime night
scoreboard players remove #timer swon_timer 1
execute if score #timer swon_timer matches 1 run title @a actionbar {"text":"灾害即将发生…","color":"red"}
execute if score #timer swon_timer matches ..0 run function swon:phase/active_start
