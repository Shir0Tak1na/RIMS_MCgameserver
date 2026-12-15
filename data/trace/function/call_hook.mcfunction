# （macro）{f:"<函数 id>"} —— 调用一个可选钩子
# 用法：data modify storage trace:data arg.f set from storage trace:data cfg.hook_weapon
#       execute if data storage trace:data arg.f run function trace:call_hook with storage trace:data arg
$function $(f)
