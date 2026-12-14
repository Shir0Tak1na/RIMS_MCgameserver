# 中途加入且 late_join=0：本局观战。切旁观并送到 bridge:arena 上空的观战点
# 由 bridge:tick 在第一次看到「br_spec 且还不是旁观」的玩家时调用（每名玩家只会进一次）
gamemode spectator @s
execute in bridge:arena run tp @s 0.5 140 0.5 0 45
execute in bridge:arena run spawnpoint @s 0 140 0
