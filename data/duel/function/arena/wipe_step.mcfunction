# 分 tick 清场推进器：每 tick 清 4 段（12 层，峰值 110,592 格），7 tick 完成全 6×6 区块清场
execute unless score #wipe_active duel_tmp matches 1 run return 0
execute store result score #chunks_loaded duel_tmp run function duel:arena/chunks_loaded
execute unless score #chunks_loaded duel_tmp matches 1 run schedule function duel:arena/wipe_step 1t
execute unless score #chunks_loaded duel_tmp matches 1 run return 0
function duel:arena/wipe_step_one
function duel:arena/wipe_step_one
function duel:arena/wipe_step_one
function duel:arena/wipe_step_one
execute if score #wipe_y duel_tmp matches ..128 run schedule function duel:arena/wipe_step 1t
execute if score #wipe_y duel_tmp matches ..128 run return 0
# 全高清空完毕：清实体并执行回调
execute in duel:arena run kill @e[type=!minecraft:player,distance=0..]
scoreboard players set #wipe_active duel_tmp 0
scoreboard players operation #cb duel_tmp = #wipe_cb duel_tmp
scoreboard players set #wipe_cb duel_tmp 0
# 回调 1：rims:plan 备场清场完成 → 选图、建图并回调 rims:plan/ready
execute if score #cb duel_tmp matches 1 if score plan_game rims_plan matches 7 if score plan_phase rims_plan matches 1..5 run function duel:plan/build_after_wipe
# 回调 2：终局/中止清理完成 → 仅在空闲态释放区块
execute if score #cb duel_tmp matches 2 if score #state duel_state matches 0 in duel:arena run function duel:arena/release_chunks
