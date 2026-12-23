$tag @s add rims_trap_owner_$(id)
$bossbar add pubb:trap_label_$(id) {"text":"陷坑 | Pitfall","color":"#55ff55","bold":true}
$bossbar set pubb:trap_label_$(id) color green
$bossbar set pubb:trap_label_$(id) max 1
$bossbar set pubb:trap_label_$(id) value 0
$bossbar set pubb:trap_label_$(id) players @s
