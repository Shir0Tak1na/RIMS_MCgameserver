scoreboard players add #lava_clock swon_tmp 1
# 所有难度统一每 2 秒（40 tick）上升 1 格
execute if score #lava_clock swon_tmp matches 40.. run function swon:disaster/effects/main/lava/rise
