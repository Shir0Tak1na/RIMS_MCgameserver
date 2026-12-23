$tag @s add rims_trap_owner_$(id)
$bossbar add pubb:trap_label_$(id) {"text":"显形陷阱 | Reveal Mine","color":"#ffffff","bold":true}
$bossbar set pubb:trap_label_$(id) color white
$bossbar set pubb:trap_label_$(id) max 1
$bossbar set pubb:trap_label_$(id) value 0
$bossbar set pubb:trap_label_$(id) players @s
