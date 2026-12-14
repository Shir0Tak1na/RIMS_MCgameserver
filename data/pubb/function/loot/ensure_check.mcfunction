# 宏：$(x) $(y) $(z) 处没有箱子就补放一个
# 只在「本次空投还没成功放过箱」时兜底；放过箱之后哪怕被玩家挖掉也不再补，避免同一箱刷出第二个神器
$execute in pubb:arena run execute unless score cp_placed drop_info matches 1 unless block $(x) $(y) $(z) #minecraft:shulker_boxes run function pubb:loot/carepackage/place with storage pubb:loot_ensure
$execute in pubb:arena run execute unless score cp_placed drop_info matches 1 if block $(x) $(y) $(z) #minecraft:shulker_boxes unless block $(x) $(y) $(z) minecraft:red_shulker_box run function pubb:loot/carepackage/place with storage pubb:loot_ensure
