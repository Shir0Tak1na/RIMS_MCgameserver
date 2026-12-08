# 宏：$(x) $(y) $(z) 处没有箱子就补放一个
$execute unless block $(x) $(y) $(z) #minecraft:shulker_boxes run function opencase:carepackage_place with storage opencase:ensure
$execute if block $(x) $(y) $(z) #minecraft:shulker_boxes unless block $(x) $(y) $(z) minecraft:red_shulker_box run function opencase:carepackage_place with storage opencase:ensure
