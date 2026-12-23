# 入场钩子（色盲派对）：必须在场地维度里执行
# round/first → player/tp_random 的 tp 用的是「当前执行维度」坐标，在主世界调用会把玩家 tp 到主世界
execute in colorparty:arena run function colorparty:round/first
