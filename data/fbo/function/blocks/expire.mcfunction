# 5 秒到期：只有该格仍是白色羊毛时才清除，避免误删别的方块，然后删除追踪标记。
execute if block ~ ~ ~ minecraft:white_wool run setblock ~ ~ ~ minecraft:air
kill @s
