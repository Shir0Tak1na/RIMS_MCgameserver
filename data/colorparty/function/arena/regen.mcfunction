# 重铺棋盘：按回合算色块大小 → 重置索引与计数 → 逐块覆盖旧棋盘
# 首局由 arena/build 调用（它已经清过整列），之后每回合由 round/next 调用。
# 不能在这里 fill air：round/next 时存活玩家还站在 y=200 的旧色块上，而重铺要
# 3~40 tick；清空后脚会跌破 #fall_min（第 3 回合起 10 tick=4.06 格，直接全员出局）。
# 新棋盘恰好铺满 20×20 格（n=ceil(20/S)，边缘 w 收窄，Σw=20），逐块 fill replace
# 覆盖旧块时脚下始终有实心方块，所以不需要先清空。
scoreboard players set #ready cp_tmp 0
scoreboard players set #ti cp_tmp 0
scoreboard players set #c1 cp_count 0
scoreboard players set #c2 cp_count 0
scoreboard players set #c3 cp_count 0
scoreboard players set #c4 cp_count 0
scoreboard players set #c5 cp_count 0
scoreboard players set #c6 cp_count 0
scoreboard players set #c7 cp_count 0
scoreboard players set #c8 cp_count 0
scoreboard players set #c9 cp_count 0
scoreboard players set #c10 cp_count 0
scoreboard players set #c11 cp_count 0
scoreboard players set #c12 cp_count 0
scoreboard players set #c13 cp_count 0
scoreboard players set #c14 cp_count 0
scoreboard players set #c15 cp_count 0
scoreboard players set #c16 cp_count 0
scoreboard players set #c17 cp_count 0
scoreboard players set #c18 cp_count 0
scoreboard players set #c19 cp_count 0
scoreboard players set #c20 cp_count 0
scoreboard players set #c21 cp_count 0
scoreboard players set #c22 cp_count 0
scoreboard players set #c23 cp_count 0
scoreboard players set #c24 cp_count 0
scoreboard players set #c25 cp_count 0
scoreboard players set #c26 cp_count 0
scoreboard players set #c27 cp_count 0
scoreboard players set #c28 cp_count 0
scoreboard players set #c29 cp_count 0
scoreboard players set #c30 cp_count 0
scoreboard players set #c31 cp_count 0
scoreboard players set #c32 cp_count 0

# 色块大小 S = clump_start - (round - 1)，最小 1：回合越靠后，连片的同色块越小
scoreboard players operation #S cp_tmp = clump_start cp_cfg
scoreboard players operation #tmp cp_tmp = round cp_round
scoreboard players remove #tmp cp_tmp 1
scoreboard players operation #S cp_tmp -= #tmp cp_tmp
execute if score #S cp_tmp < #one cp_tmp run scoreboard players set #S cp_tmp 1
# 一边的块数 n = ceil(20 / S)
scoreboard players operation #n cp_tmp = #20 cp_tmp
scoreboard players operation #n cp_tmp += #S cp_tmp
scoreboard players remove #n cp_tmp 1
scoreboard players operation #n cp_tmp /= #S cp_tmp
scoreboard players operation #n_chunks cp_tmp = #n cp_tmp
scoreboard players operation #n_chunks cp_tmp *= #n cp_tmp
scoreboard players operation #area cp_tmp = #S cp_tmp
scoreboard players operation #area cp_tmp *= #S cp_tmp
