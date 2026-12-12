# 按预告倒计时给粒子换色：绿 → 黄 → 红；轰炸阶段保持红色
# 颜色值用字符串存储，避免宏替换时带出 double 的 d 后缀
data modify storage rims:bomb r set value "0.15"
data modify storage rims:bomb g set value "1.0"
data modify storage rims:bomb b set value "0.15"
execute if score #bomb_state safe_zone matches 2 if score #bomb_cd safe_zone matches ..266 run data modify storage rims:bomb r set value "1.0"
execute if score #bomb_state safe_zone matches 2 if score #bomb_cd safe_zone matches ..266 run data modify storage rims:bomb g set value "0.85"
execute if score #bomb_state safe_zone matches 2 if score #bomb_cd safe_zone matches ..266 run data modify storage rims:bomb b set value "0.10"
execute if score #bomb_state safe_zone matches 2 if score #bomb_cd safe_zone matches ..133 run data modify storage rims:bomb r set value "1.0"
execute if score #bomb_state safe_zone matches 2 if score #bomb_cd safe_zone matches ..133 run data modify storage rims:bomb g set value "0.10"
execute if score #bomb_state safe_zone matches 2 if score #bomb_cd safe_zone matches ..133 run data modify storage rims:bomb b set value "0.05"
execute if score #bomb_state safe_zone matches 3 run data modify storage rims:bomb r set value "1.0"
execute if score #bomb_state safe_zone matches 3 run data modify storage rims:bomb g set value "0.10"
execute if score #bomb_state safe_zone matches 3 run data modify storage rims:bomb b set value "0.05"
