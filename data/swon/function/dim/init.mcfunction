# 世界边界 size 使用直径；512 格半径对应 1024 格边长。
# reload 时若 SWON 正在进行，不要覆盖阶段结算或 deathmatch 的边界。
# 维度先钉住再判断：世界边界是「每个维度一份」，不能指望 /reload 的调用者恰好站在场地里。
execute in swon:arena unless score #state swon_state matches 1..4 run worldborder center 119.5 119.5
execute in swon:arena unless score #state swon_state matches 1..4 run worldborder set 1024
