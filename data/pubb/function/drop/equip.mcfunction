# 单人装备：鞘翅 + 3 发烟花 + 12 秒缓降（给来不及按空格的人一点缓冲）
# 磨损的鞘翅：432 上限里只剩 132，够一次完整滑翔，但明显是消耗品
# 本局发放的鞘翅带标记，落地只回收自己发放的那批，不误删战利品/他人掉落的鞘翅
item replace entity @s armor.chest with minecraft:elytra[minecraft:damage=300,minecraft:custom_data={pubb_drop_elytra:1b}]
give @s minecraft:firework_rocket[minecraft:fireworks={flight_duration:2}] 3
effect give @s minecraft:slow_falling 12 0 true
