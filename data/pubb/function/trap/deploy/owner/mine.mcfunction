$tag @s add rims_trap_owner_$(id)
$bossbar add pubb:trap_label_$(id) {"text":"地雷 | Mine","color":"#ff5555","bold":true}
$bossbar set pubb:trap_label_$(id) color red
$bossbar set pubb:trap_label_$(id) max 1
$bossbar set pubb:trap_label_$(id) value 0
$bossbar set pubb:trap_label_$(id) players @s
