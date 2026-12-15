# （macro）{f:"<函数 id>"} —— 调用「需要参数」的钩子：参数一律是 trace:data k
# 注意：无参钩子（武器名 / 飘字）用 trace:call_hook；宏函数钩子必须走这里 ——
#       直接 function $(f) 不带 with storage，宏函数会因为缺参整条失败（淘汰播报就是这么丢的）
$function $(f) with storage trace:data k
