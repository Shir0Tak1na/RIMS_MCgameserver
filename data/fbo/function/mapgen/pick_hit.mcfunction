# 锁定当前队首（pick 已按原顺序复制，未减去的 r 只用于定位）。
scoreboard players set #hit fbo_mapgen 1
data modify storage fbo:mapgen sel set from storage fbo:mapgen queue[0]
