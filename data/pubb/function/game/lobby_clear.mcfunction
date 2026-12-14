# 大厅里清理一名玩家：清背包 / 鞘翅 / 末影箱 / 药水
# 由 game/lobby 只对「生存 / 冒险」的玩家调用 —— 创造与旁观是观众，不动他们的背包
clear @s
clear @s minecraft:elytra
data modify entity @s EnderItems set value []
effect clear @s
