# FBO MapGen | 手动一键预览：仅空闲时可用。保留区块、全清竞技场（含残留实体）、再抽一张整图。
# 对局/报名进行中不会清场。此函数不改变地图编号配置，也不启动对局。
execute if score #state fbo_state matches 1..2 run tellraw @a [{"text":"[FBO MapGen] ","color":"light_purple","bold":true},{"text":"对局或报名进行中，不能在此时重建预览场地。","color":"red"}]
execute if score #state fbo_state matches 1..2 run return 0
execute in fbo:arena run function fbo:arena/reserve_chunks
execute in fbo:arena run function fbo:arena/wipe
execute in fbo:arena run function fbo:mapgen/run
