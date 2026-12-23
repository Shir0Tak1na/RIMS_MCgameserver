# 收尾时释放仍在计时中的实体，避免残留标签进入下一局
scoreboard players reset @e[tag=swon_hurricane_held] swon_hurricane
tag @e[tag=swon_hurricane_held] remove swon_hurricane_held
kill @e[tag=swon_hurricane]
scoreboard players set #hurricane_dir swon_tmp 0
