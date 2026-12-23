$tag @s add rims_trap_owner_$(id)
$bossbar add pubb:trap_label_$(id) {"text":"迟滞陷阱 | Dread Mine","color":"#777777","bold":true}
$bossbar set pubb:trap_label_$(id) color white
$bossbar set pubb:trap_label_$(id) max 1
$bossbar set pubb:trap_label_$(id) value 0
$bossbar set pubb:trap_label_$(id) players @s
