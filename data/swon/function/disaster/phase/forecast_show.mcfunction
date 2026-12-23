# 宏：name / name_en / lvl 由 forecast_entry 备好
$tellraw @a [{"text":"[预告] ","color":"gold"},{"text":"$(name)","color":"yellow","bold":true},{"text":"（","color":"dark_gray"},{"text":"$(name_en)","color":"gray"},{"text":"）· 等级 $(lvl)","color":"dark_gray"}]
