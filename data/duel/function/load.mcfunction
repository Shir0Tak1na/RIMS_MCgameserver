# Duel 单挑：初始化计分板与默认配置（可重复调用，绝不重置运行中的状态）。
scoreboard objectives add duel_state dummy
scoreboard objectives add rims_kf dummy "RIMS Killfeed"
scoreboard objectives add duel_cfg dummy
scoreboard objectives add duel_tmp dummy
scoreboard objectives add duel_slot dummy
scoreboard objectives add duel_wins dummy
scoreboard objectives add duel_rx dummy
scoreboard objectives add duel_ry dummy
scoreboard objectives add duel_rz dummy
scoreboard objectives add duel_hp_last dummy
scoreboard objectives add duel_heal dummy
scoreboard objectives add duel_py dummy
scoreboard objectives add duel_death deathCount
scoreboard objectives add duel_join trigger "Duel Join"
scoreboard objectives add duel_spec trigger "Duel Spectate"
scoreboard objectives add duel_match dummy
scoreboard objectives add duel_gm dummy
scoreboard objectives add duel_bolt dummy
scoreboard objectives add duel_bolt_off dummy
scoreboard objectives add duel_bolt_sel dummy
execute unless score #match duel_tmp matches 0.. run scoreboard players set #match duel_tmp 0
execute unless score #state duel_state matches 0.. run scoreboard players set #state duel_state 0
execute unless score #signup duel_tmp matches 0.. run scoreboard players set #signup duel_tmp 0
execute unless score #countdown duel_tmp matches 0.. run scoreboard players set #countdown duel_tmp 0
execute unless score #elapsed duel_tmp matches 0.. run scoreboard players set #elapsed duel_tmp 0
execute unless score #req_kit duel_tmp matches -2147483648.. run scoreboard players set #req_kit duel_tmp -1
execute unless score #regen_saved duel_tmp matches 0.. run scoreboard players set #regen_saved duel_tmp 0
execute unless score #wipe_active duel_tmp matches 0.. run scoreboard players set #wipe_active duel_tmp 0
execute unless score #wipe_cb duel_tmp matches 0.. run scoreboard players set #wipe_cb duel_tmp 0
# 默认配置（仅在首次缺失时写入）
execute unless score kit duel_cfg matches 1.. run scoreboard players set kit duel_cfg 1
# 地图选择：0=按 Kit 对应地图池自动轮换；>=1=强制指定地图编号（便于单图测试）
execute unless score map duel_cfg matches 0.. run scoreboard players set map duel_cfg 0
execute unless score #last_map_p1 duel_tmp matches 0.. run scoreboard players set #last_map_p1 duel_tmp 0
execute unless score #last_map_p2 duel_tmp matches 0.. run scoreboard players set #last_map_p2 duel_tmp 0
execute unless score signup_sec duel_cfg matches 10.. run scoreboard players set signup_sec duel_cfg 60
execute unless score fight_sec duel_cfg matches 30.. run scoreboard players set fight_sec duel_cfg 300
