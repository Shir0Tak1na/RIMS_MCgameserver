# 只提示场地内的存活玩家；受击冷却中的玩家保留伤害提示
$execute as @a[tag=swon_alive,scores={swon_ab_cd=0}] at @s if dimension swon:arena run title @s actionbar [{"text":"灾害生效中 · ","color":"gold"},{"text":"$(name)","color":"yellow"},{"text":" ","color":"gray"},{"text":"$(lvl)","color":"gray"}]
