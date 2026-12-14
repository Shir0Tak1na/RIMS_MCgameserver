# 兜底撤离：结算/中止后，把还留在任何一个场地维度里的玩家统统送回主世界
# （结算时漏掉的人——迟到观众、刚好死在这个 tick 的人——靠这一手收尾）
execute as @a if dimension pubb:arena run function rims:dim/to_overworld
execute as @a if dimension bridge:arena run function rims:dim/to_overworld
execute as @a if dimension colorparty:arena run function rims:dim/to_overworld
