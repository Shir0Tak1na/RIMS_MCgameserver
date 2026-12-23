# 开局预备：起飞后 2 秒不判落地，避免传送当 tick 的 OnGround 仍是旧值（与 PUBB 空投一致）
execute if score #prepare_grace swon_tmp matches 1.. run scoreboard players remove #prepare_grace swon_tmp 1
execute if score #prepare_grace swon_tmp matches 1.. run return 0

# 单个玩家落地后立即清缓降；仍活着的跳伞者才参与「全员落地」判断
execute as @a[tag=swon_alive,tag=swon_skydiving,nbt={OnGround:1b}] at @s if dimension swon:arena run effect clear @s minecraft:slow_falling
execute as @a[tag=swon_alive,tag=swon_skydiving,nbt={OnGround:1b}] at @s if dimension swon:arena run tag @s remove swon_skydiving
execute if entity @a[tag=swon_alive,tag=swon_skydiving] run return 0

# 全员落地后开始 cfg_transition 秒预备缓冲；预备期间尚未激活任何灾害
scoreboard players set #prepare_wait swon_tmp 0
scoreboard players operation #timer swon_timer = cfg_transition swon_cfg
scoreboard players operation #timer swon_timer *= #20 swon_tmp
tellraw @a [{"text":"[天弃之子] 全员已落地，","color":"yellow"},{"score":{"name":"cfg_transition","objective":"swon_cfg"}},{"text":" 秒预备时间开始。","color":"yellow"}]
# 跳伞落地可能吃到摔落/环境伤害：进入预备时回满一次，保证开局是满血
execute as @a[tag=swon_alive] run effect give @s minecraft:instant_health 1 20 true
execute as @a[tag=swon_alive] run title @s subtitle [{"text":"预备 "},{"score":{"name":"cfg_transition","objective":"swon_cfg"}},{"text":" 秒 · 第 1 阶段即将开始","color":"yellow"}]
# cue 3：转场时间
function rims:music/swon_transition
