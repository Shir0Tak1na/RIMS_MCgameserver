# 每 100 tick 把场地时钟拨回正午：time pause 可用时这就是空操作（已在正午），
# 不可用时也能让太阳停在正午附近（每天 24000 tick，±100 tick 的偏移看不出来）。
execute in pubb:arena run time set noon
execute in bridge:arena run time set noon
execute in colorparty:arena run time set noon
