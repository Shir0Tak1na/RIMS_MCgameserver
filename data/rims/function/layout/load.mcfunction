# 通用自定义物品栏布局系统（rims:layout）：供战桥、Duel 及后续玩法共用
scoreboard objectives add rims_layout dummy "RIMS Layout"
scoreboard objectives add rims_layout_cmd trigger "Kit Layout"
execute unless score #next rims_layout matches 0.. run scoreboard players set #next rims_layout 0
