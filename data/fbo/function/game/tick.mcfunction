# 自调度循环入口。调度器默认上下文在主世界，显式切换到 FBO 擂台再执行。
execute in fbo:arena run function fbo:game/tick_in_arena
