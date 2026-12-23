# 入场空投：玩家从场地上空降落（不是投放物资箱）
# 每人一个随机落点，落在该列地面 +40 格，缓降 40 秒，落地不摔伤
execute as @a[tag=swon_alive] run function swon:game/skydive_one
