# 天气是全服共享的（存档里只有一份 data/minecraft/weather.dat），所以「场地无天气」
# 只能全局关：先清成晴，再关掉天气循环。主世界同样不会下雨，需要恢复就 doWeatherCycle true。
weather clear
gamerule doWeatherCycle false
