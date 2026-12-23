# 消耗品开始使用时先按参战编号记录 ID，等 consume_item 触发后再清除
$data modify storage swon:runtime extinction_items.$(id) set value "$(item)"
