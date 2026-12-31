# 自检：告诉你现在在哪个维度（at @s 保证判的是玩家本体，不是命令来源）
execute at @s if dimension pubb:arena run tellraw @s {"text":"你在 pubb:arena（PUBB 场地）","color":"aqua"}
execute at @s if dimension bridge:arena run tellraw @s {"text":"你在 bridge:arena（战桥场地）","color":"aqua"}
execute at @s if dimension colorparty:arena run tellraw @s {"text":"你在 colorparty:arena（色盲派对场地）","color":"aqua"}
execute at @s if dimension swon:arena run tellraw @s {"text":"你在 swon:arena（天弃之子场地）","color":"dark_aqua"}
execute at @s if dimension duel:arena run tellraw @s {"text":"你在 duel:arena（单挑场地）","color":"aqua"}
execute at @s if dimension pit:arena run tellraw @s {"text":"你在 pit:arena（天坑场地）","color":"aqua"}
execute at @s if dimension minecraft:overworld run tellraw @s {"text":"你在 minecraft:overworld（主世界）","color":"gray"}
execute at @s if dimension minecraft:the_nether run tellraw @s {"text":"你在 minecraft:the_nether","color":"gray"}
execute at @s if dimension minecraft:the_end run tellraw @s {"text":"你在 minecraft:the_end","color":"gray"}
