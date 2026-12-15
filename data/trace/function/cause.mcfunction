# （macro）{cause_store, cause_path} —— 把玩法写的伤害类型文案抄进 ctx.cause
$data modify storage trace:data ctx.cause set from storage $(cause_store) $(cause_path)
