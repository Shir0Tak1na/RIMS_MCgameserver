# 场地内未编队且 late_join=0：本局观战。切旁观并送到 bridge:arena 上空的观战点
# 由 bridge:tick 只给 bridge:arena 内的无队标玩家发 br_spec 后调用（每名玩家只会进一次）；场外玩家不会被拉来观战
gamemode spectator @s
execute in bridge:arena run tp @s 0.5 140 0.5 0 45
execute in bridge:arena run spawnpoint @s 0 140 0
