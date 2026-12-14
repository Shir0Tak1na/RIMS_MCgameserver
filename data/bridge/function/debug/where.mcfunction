# 用法：站在洞口里执行 /function bridge:debug/where
# 输出：你的队伍标签 + 你所在的洞口判定盒会给哪一队加分
execute in bridge:arena run execute if entity @s[tag=br_red,tag=br_blue] run tellraw @s {"text":"[战桥] 队伍异常：你同时带着 br_red 和 br_blue 两个标签","color":"red"}
execute in bridge:arena run execute if entity @s[tag=br_red,tag=!br_blue] run tellraw @s {"text":"[战桥] 你的队伍：红队（br_red）","color":"red"}
execute in bridge:arena run execute if entity @s[tag=br_blue,tag=!br_red] run tellraw @s {"text":"[战桥] 你的队伍：蓝队（br_blue）","color":"blue"}
execute in bridge:arena run execute unless entity @s[tag=br_red] unless entity @s[tag=br_blue] run tellraw @s {"text":"[战桥] 你的队伍：未分队","color":"gray"}
execute in bridge:arena run execute if entity @s[x=-1,y=81,z=38,dx=2,dy=3,dz=2] run tellraw @s {"text":"[战桥] 你在【红队进攻目标】（z 38..40）：只有红队进入才加分","color":"gold"}
execute in bridge:arena run execute if entity @s[x=-1,y=81,z=-40,dx=2,dy=3,dz=2] run tellraw @s {"text":"[战桥] 你在【蓝队进攻目标】（z -40..-38）：只有蓝队进入才加分","color":"gold"}
execute in bridge:arena run execute unless entity @s[x=-1,y=81,z=38,dx=2,dy=3,dz=2] unless entity @s[x=-1,y=81,z=-40,dx=2,dy=3,dz=2] run tellraw @s {"text":"[战桥] 你不在任何洞口判定盒里","color":"gray"}
