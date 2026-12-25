# add/blind 收尾：tick 每次给的是 2 秒效果，事件结束后必须立即撤掉，不能等自然过期
effect clear @a[tag=swon_participant,distance=0..] minecraft:blindness
effect clear @a[tag=swon_participant,distance=0..] minecraft:darkness
