execute unless entity @s[tag=rims_knock_active] run return 0
$execute at @s unless block ~$(dx) ~$(dy) ~$(dz) #pubb:projectile_passable run tag @s remove rims_knock_active
$execute at @s unless block ~$(dx) ~$(hdy) ~$(dz) #pubb:projectile_passable run tag @s remove rims_knock_active
$execute at @s if block ~$(dx) ~$(dy) ~$(dz) #pubb:projectile_passable if block ~$(dx) ~$(hdy) ~$(dz) #pubb:projectile_passable run tp @s ~$(dx) ~$(dy) ~$(dz)
