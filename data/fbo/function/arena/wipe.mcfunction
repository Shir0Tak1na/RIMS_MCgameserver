# 地图接口：发车前由 game/start 在 fbo:arena 内调用。清空整块已加载管理区（x/z=-32..31，y=-64..319）。
# 每段 64×64×7=28672 格，低于原版 fill 上限 32768；最后一段只到 y=319（高 6）。
# 然后清掉该独占维度里的所有非玩家实体，避免旧地图的展示实体、标记、箭等残留。
# 注：正常发车与 mapgen/all 已改用分 tick 的 fbo:arena/wipe_start；本文件保留作同步手动兜底。
schedule clear fbo:arena/wipe_step
fill -32 -64 -32 31 -58 31 minecraft:air
fill -32 -57 -32 31 -51 31 minecraft:air
fill -32 -50 -32 31 -44 31 minecraft:air
fill -32 -43 -32 31 -37 31 minecraft:air
fill -32 -36 -32 31 -30 31 minecraft:air
fill -32 -29 -32 31 -23 31 minecraft:air
fill -32 -22 -32 31 -16 31 minecraft:air
fill -32 -15 -32 31 -9 31 minecraft:air
fill -32 -8 -32 31 -2 31 minecraft:air
fill -32 -1 -32 31 5 31 minecraft:air
fill -32 6 -32 31 12 31 minecraft:air
fill -32 13 -32 31 19 31 minecraft:air
fill -32 20 -32 31 26 31 minecraft:air
fill -32 27 -32 31 33 31 minecraft:air
fill -32 34 -32 31 40 31 minecraft:air
fill -32 41 -32 31 47 31 minecraft:air
fill -32 48 -32 31 54 31 minecraft:air
fill -32 55 -32 31 61 31 minecraft:air
fill -32 62 -32 31 68 31 minecraft:air
fill -32 69 -32 31 75 31 minecraft:air
fill -32 76 -32 31 82 31 minecraft:air
fill -32 83 -32 31 89 31 minecraft:air
fill -32 90 -32 31 96 31 minecraft:air
fill -32 97 -32 31 103 31 minecraft:air
fill -32 104 -32 31 110 31 minecraft:air
fill -32 111 -32 31 117 31 minecraft:air
fill -32 118 -32 31 124 31 minecraft:air
fill -32 125 -32 31 131 31 minecraft:air
fill -32 132 -32 31 138 31 minecraft:air
fill -32 139 -32 31 145 31 minecraft:air
fill -32 146 -32 31 152 31 minecraft:air
fill -32 153 -32 31 159 31 minecraft:air
fill -32 160 -32 31 166 31 minecraft:air
fill -32 167 -32 31 173 31 minecraft:air
fill -32 174 -32 31 180 31 minecraft:air
fill -32 181 -32 31 187 31 minecraft:air
fill -32 188 -32 31 194 31 minecraft:air
fill -32 195 -32 31 201 31 minecraft:air
fill -32 202 -32 31 208 31 minecraft:air
fill -32 209 -32 31 215 31 minecraft:air
fill -32 216 -32 31 222 31 minecraft:air
fill -32 223 -32 31 229 31 minecraft:air
fill -32 230 -32 31 236 31 minecraft:air
fill -32 237 -32 31 243 31 minecraft:air
fill -32 244 -32 31 250 31 minecraft:air
fill -32 251 -32 31 257 31 minecraft:air
fill -32 258 -32 31 264 31 minecraft:air
fill -32 265 -32 31 271 31 minecraft:air
fill -32 272 -32 31 278 31 minecraft:air
fill -32 279 -32 31 285 31 minecraft:air
fill -32 286 -32 31 292 31 minecraft:air
fill -32 293 -32 31 299 31 minecraft:air
fill -32 300 -32 31 306 31 minecraft:air
fill -32 307 -32 31 313 31 minecraft:air
fill -32 314 -32 31 319 31 minecraft:air
kill @e[type=!minecraft:player]
scoreboard players set #wipe_active fbo_tmp 0
scoreboard players set #wipe_done fbo_tmp 1
