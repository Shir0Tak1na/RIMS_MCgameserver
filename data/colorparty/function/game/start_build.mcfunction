# 区块加载完成后的真正建场；建完把玩家放到等待平台
scoreboard players set #build_wait cp_tmp -1
execute if score regen_floor cp_cfg matches 1 run function colorparty:arena/build
execute if score regen_floor cp_cfg matches 0 unless score #ready cp_tmp matches 1 run function colorparty:arena/build
# 场地现成：计划管理器在跑就通知它开倒计时；没有计划（手工 build）时才走旧路径
execute if score regen_floor cp_cfg matches 0 if score #ready cp_tmp matches 1 if score plan_game rims_plan matches 3 run function rims:plan/ready
execute if score regen_floor cp_cfg matches 0 if score #ready cp_tmp matches 1 if score plan_phase rims_plan matches 0 run function colorparty:game/to_countdown
