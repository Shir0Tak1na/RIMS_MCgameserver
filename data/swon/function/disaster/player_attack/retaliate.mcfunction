# 直接用 ×0.01 的 double（与换心链接同法）：旧写法把余数 ×10 拼成小数位，4.05 HP 会变成 4.50
execute store result storage swon:runtime thorns.amount double 0.01 run scoreboard players get #hit_damage_cent swon_tmp
function swon:disaster/player_attack/retaliate_macro with storage swon:runtime thorns
