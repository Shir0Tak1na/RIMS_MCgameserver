# /trigger 命令索引入口：玩家执行 /trigger rims_help set N 后在这里分发
execute as @a[scores={rims_help=1..}] run function rims:help/dispatch
scoreboard players set @a[scores={rims_help=1..}] rims_help 0
