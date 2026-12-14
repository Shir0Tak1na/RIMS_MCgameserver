# 宏：$(x) $(y) $(z) 为箱子方块；烟花在它上方 140 格炸开（越过云层，不被建筑遮挡）
# 用 positioned 而不是在坐标里做加法，宏不能算数
$execute in pubb:arena run execute positioned $(x).5 $(y) $(z).5 run summon firework_rocket ~ ~140 ~ {Life:0,FireworksItem:{id:"minecraft:firework_rocket",components:{"minecraft:fireworks":{flight_duration:1,explosions:[{shape:"large_ball",colors:[16711680],fade_colors:[16777215],has_trail:true,has_twinkle:true}]}}}}
