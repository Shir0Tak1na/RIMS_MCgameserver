# 兜底撤离：结算/中止后，把还留在任何一个场地维度里的玩家统统送回主世界
# 注意：execute if dimension 判的是「命令来源所在维度」。settle 是 schedule 调的，
# 来源是主世界；所以必须先用 at @s 把来源挪到玩家自己身上，否则条件恒假、一个人都撤不回来。
execute as @a at @s if dimension pubb:arena run function rims:dim/to_overworld
execute as @a at @s if dimension bridge:arena run function rims:dim/to_overworld
execute as @a at @s if dimension colorparty:arena run function rims:dim/to_overworld
execute as @a at @s if dimension swon:arena run function rims:dim/to_overworld
execute as @a at @s if dimension duel:arena run function rims:dim/to_overworld
execute as @a at @s if dimension pit:arena run function rims:dim/to_overworld
