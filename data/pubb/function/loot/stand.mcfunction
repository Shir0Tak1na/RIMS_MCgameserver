# 用于召唤储存坐标的实体，具体坐标由 positionselected 写入
execute in pubb:arena run kill @e[type=armor_stand,tag=care_package_marker]
execute in pubb:arena run summon armor_stand -1 320 -1 {Tags:["care_package_marker"],Invisible:true,NoGravity:false,Marker:true,Invulnerable:true,Glowing:true,CustomName:{"text":"Care_Package_Marker"}}
