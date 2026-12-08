# 宏：确认第二格真的放成了箱子（两格都在才允许清包）
$execute if block ~$(dx) ~$(dy) ~$(dz) minecraft:chest run scoreboard players set #c_ok rims_game 1
