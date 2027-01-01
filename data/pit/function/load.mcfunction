# 天坑 The Pit：独立初始化，可重复调用；不读取、不重置其他玩法状态。
scoreboard objectives add pit_state dummy "天坑状态"
scoreboard objectives add pit_cfg dummy "天坑配置"
scoreboard objectives add pit_tmp dummy
scoreboard objectives add pit_gold dummy "天坑金币"
scoreboard objectives add pit_xp dummy "天坑经验"
scoreboard objectives add pit_level dummy "天坑等级"
scoreboard objectives add pit_kills dummy "天坑击杀"
scoreboard objectives add pit_deaths deathCount
scoreboard objectives add pit_death_total dummy "天坑累计死亡"
scoreboard objectives add pit_streak dummy "天坑连杀"
scoreboard objectives add pit_best dummy "天坑最高连杀"
scoreboard objectives add pit_prestige dummy "天坑转生"
scoreboard objectives add pit_health health
scoreboard objectives add pit_rank dummy "天坑 · 击杀榜"
scoreboard objectives add pit_sid dummy "天坑 · 会话编号"
scoreboard players add #sid pit_tmp 0
execute unless score #state pit_state matches 0..1 run scoreboard players set #state pit_state 0
execute unless score #uptime pit_tmp matches 0.. run scoreboard players set #uptime pit_tmp 0
execute unless score #hud_t pit_tmp matches 0.. run scoreboard players set #hud_t pit_tmp 0
scoreboard players add #hud_t pit_tmp 0
execute unless score #scan_t pit_tmp matches 0..99 run scoreboard players set #scan_t pit_tmp 0
scoreboard players add #scan_t pit_tmp 0
function pit:config/defaults
