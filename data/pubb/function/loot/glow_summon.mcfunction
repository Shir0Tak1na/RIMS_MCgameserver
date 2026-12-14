# 宏：在箱子所在格的中心（$(x).5, $(y), $(z).5）召唤发光标记
# 保留碰撞箱以渲染发光轮廓；烟花已抬高 3 格，不会撞到它
$execute in pubb:arena run summon minecraft:armor_stand $(x).5 $(y) $(z).5 {Invisible:1b,Glowing:1b,NoGravity:1b,Invulnerable:1b,Silent:1b,Tags:["cp_glow"]}
