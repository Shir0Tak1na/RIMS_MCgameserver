# 色盲派对探针：状态 / 轮次 / 存活 / 棋盘完整性
scoreboard objectives add probe dummy
tellraw @s [{"text":"── 色盲派对 ──","color":"yellow"}]
tellraw @s [{"text":"state ","color":"gray"},{"score":{"name":"state","objective":"cp_state"}},{"text":"  round ","color":"gray"},{"score":{"name":"round","objective":"cp_round"}},{"text":"  #ready ","color":"gray"},{"score":{"name":"#ready","objective":"cp_tmp"}},{"text":"  #countdown ","color":"gray"},{"score":{"name":"#countdown","objective":"cp_tmp"}},{"text":"  timer ","color":"gray"},{"score":{"name":"timer","objective":"cp_time"}}]
execute store result score #a probe run execute if entity @a[tag=cp_alive]
execute store result score #j probe run execute if entity @a[tag=cp_joined]
tellraw @s [{"text":"存活 ","color":"gray"},{"score":{"name":"#a","objective":"probe"}},{"text":"  登记 ","color":"gray"},{"score":{"name":"#j","objective":"probe"}}]
execute in colorparty:arena unless block 0 200 0 minecraft:air run tellraw @s [{"text":"棋盘：在位（y200 中心有方块）","color":"green"}]
execute in colorparty:arena if block 0 200 0 minecraft:air run tellraw @s [{"text":"棋盘：缺失（y200 中心是空气）","color":"red"}]
execute in colorparty:arena if block -30 200 -30 minecraft:air run tellraw @s [{"text":"棋盘左上角是空气（可能还没建完）","color":"yellow"}]
