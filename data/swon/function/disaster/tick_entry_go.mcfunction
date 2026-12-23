# 在事件 tick 之前写它自己的原因：多种灾害并存时，不能用激活时最后写入的（多半是条款/附加刑）
$data modify storage swon:trace cause set value "$(name) $(lvl)"
$data modify storage swon:trace env set value "$(name) $(lvl)"
$function swon:disaster/events/$(id)/tick with storage swon:runtime current
