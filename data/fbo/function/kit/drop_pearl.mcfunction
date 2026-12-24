# 在随机一名存活玩家上方 30 格生成一颗末影珍珠，延迟 10 秒可拾取；计分归零后从下一周期重新计时。
execute at @a[tag=fbo_alive,sort=random,limit=1] in fbo:arena run summon minecraft:item ~ ~30 ~ {Item:{id:"minecraft:ender_pearl",count:1},Motion:[0.0d,-0.2d,0.0d],PickupDelay:10s,Tags:["fbo_pearl_drop"]}
scoreboard players set #pearl_timer fbo_tmp 0
