# 自检：告诉你现在在哪个维度
execute if dimension pubb:arena run tellraw @s {"text":"你在 pubb:arena（PUBB 场地）","color":"aqua"}
execute if dimension bridge:arena run tellraw @s {"text":"你在 bridge:arena（战桥场地）","color":"aqua"}
execute if dimension colorparty:arena run tellraw @s {"text":"你在 colorparty:arena（色盲派对场地）","color":"aqua"}
execute if dimension minecraft:overworld run tellraw @s {"text":"你在 minecraft:overworld（主世界）","color":"gray"}
execute if dimension minecraft:the_nether run tellraw @s {"text":"你在 minecraft:the_nether","color":"gray"}
execute if dimension minecraft:the_end run tellraw @s {"text":"你在 minecraft:the_end","color":"gray"}
