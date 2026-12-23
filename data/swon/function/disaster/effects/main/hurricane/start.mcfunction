# 中心位于地表上空；吸取半径、移动速度由 tick 按难度执行
# 风眼放在场地中心、地表上方 1 格（不是上方 11 格）；半径/吸入用三维 distance，落地玩家与风眼的 y 差才不再吃掉有效半径
execute positioned 119.5 319 119.5 positioned over motion_blocking_no_leaves run summon minecraft:marker ~ ~1 ~ {Tags:["swon_hurricane"]}
scoreboard players set #hurricane_dir swon_tmp 1
