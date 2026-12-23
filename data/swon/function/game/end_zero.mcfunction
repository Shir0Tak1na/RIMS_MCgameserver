# 场上没人活着：单人局=挑战结束，多人局=平局（不依赖调用方 as）
# 参赛者全部离开场地也必须结算，不能因 #participants=0 永久卡住
execute if score #solo swon_tmp matches 1 run function swon:game/solo_finish
execute if score #solo swon_tmp matches 1 run return 0
function swon:game/draw
