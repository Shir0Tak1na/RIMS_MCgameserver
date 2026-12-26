# 宏：在 $(x) $(y) $(z) 放空投箱（带自定义名与战利品表）
# 只放原生带表箱；神器与三类补给全部由 draw/carepackage 原生抽取。
# 没有放置时 insert / 替换保底；容量上限保证 27 格内必含神器。
$execute in pubb:arena run setblock $(x) $(y) $(z) minecraft:red_shulker_box{CustomName:{text:"CarePackage",color:"#fe5533",bold:true},LootTable:"pubb:draw/carepackage"} replace
$execute in pubb:arena run execute if block $(x) $(y) $(z) minecraft:red_shulker_box run scoreboard players set cp_placed drop_info 1
