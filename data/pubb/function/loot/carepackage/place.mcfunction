# 宏：在 $(x) $(y) $(z) 放空投箱（带自定义名与战利品表）
# 原版 shulker_box 的掉落表会 copy_components[container_loot]，挖走未开的箱体也会带着 LootTable，之后再开仍只出 1 件
$execute in pubb:arena run setblock $(x) $(y) $(z) minecraft:red_shulker_box{CustomName:{text:"CarePackage",color:"#fe5533",bold:true},LootTable:"pubb:draw/carepackage"} replace
$execute in pubb:arena run execute if block $(x) $(y) $(z) minecraft:red_shulker_box run scoreboard players set cp_placed drop_info 1
