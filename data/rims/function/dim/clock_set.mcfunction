# 把三个场地维度的时钟拨到正午（6000 tick）
# 26.3 的 /time 带 clock 参数：不写 clock 时作用于「当前维度的默认时钟」，
# 所以这里用 execute in <dim> 把上下文切到目标维度即可。
execute in pubb:arena run time set noon
execute in bridge:arena run time set noon
execute in colorparty:arena run time set noon
