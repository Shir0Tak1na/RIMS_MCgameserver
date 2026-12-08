# 用于召唤储存坐标的实体，具体坐标由 positionselected 写入
kill @e[type=armor_stand,tag=care_package_marker]
summon armor_stand ~ ~ ~ {Tags:["care_package_marker"],Invisible:true,NoGravity:false,Marker:true,Invulnerable:true,Glowing:true,CustomName:{"text":"Care_Package_Marker"}}
