# @s = 挨打的人（minecraft:entity_hurt_player 成就奖励）
advancement revoke @s only bridge:trace/hurt
# 只在战桥场地里记：同一份成就对全场玩家都会触发，别把主世界/大逃杀的掉血也算进来
execute if dimension bridge:arena run function trace:hurt
