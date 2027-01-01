# PUBB extended items: objectives, serials and safe defaults. Reload keeps running counters.
scoreboard objectives add rx_pid dummy
scoreboard objectives add rx_owner dummy
scoreboard objectives add rx_age dummy
scoreboard objectives add rx_life dummy
scoreboard objectives add rx_type dummy
scoreboard objectives add rx_roll dummy
scoreboard objectives add rx_trap_id dummy
scoreboard objectives add rx_trap_age dummy
scoreboard objectives add rx_trap_type dummy
scoreboard objectives add rx_trap_radius dummy
scoreboard objectives add rx_knock_age dummy
scoreboard objectives add rx_vec dummy
scoreboard objectives add rx_kx dummy
scoreboard objectives add rx_ky dummy
scoreboard objectives add rx_kz dummy
scoreboard objectives add rx_ktime dummy
scoreboard objectives add rx_sx dummy
scoreboard objectives add rx_sy dummy
scoreboard objectives add rx_sz dummy
scoreboard objectives add rx_sh dummy
scoreboard players add #next rx_pid 0
scoreboard players add #next rx_trap_id 0
scoreboard players set #rx_knock_num rx_vec 3
scoreboard players set #rx_knock_den rx_vec 4
scoreboard players set #rx_knock_sub rx_vec 16
scoreboard objectives add rx_obs dummy
scoreboard objectives add rx_done dummy
# 清理旧版跨回调共享 tag（新版只在单次受害者回调内使用临时 target tag）
tag @a remove rims_ext_victim
tag @a remove rims_mush_pending
tag @a remove rims_ext_target
tag @a remove rims_mush_target
