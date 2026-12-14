# 一次建场：清空整列 → 交给 regen 算色块并铺第一张棋盘
# 2026-12-14：取消 y300 的备份层（clone 快照）。每回合都重新生成棋盘，快照已经没用；
# 而且那条 60×60 的背板悬在场地正上方 100 格，会挡天光、拖光影性能。
scoreboard players set #ready cp_tmp 0
# 清空范围一直到 y301，是为了把老存档里残留的备份层一起扫掉
execute in colorparty:arena run fill -32 198 -32 31 301 31 minecraft:air

scoreboard players set #gen_mode cp_tmp 1
function colorparty:arena/regen
function colorparty:ui/setup
