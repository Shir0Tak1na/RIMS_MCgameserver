# ============================================================
# 已发布玩法维度的世界边界（SWON 自己设半径 512；overworld 不在这里动）
# 由 rims:load 调用
# 已发布维度初始一律 100000：远到看不见蓝色边界墙；玩法自己需要缩圈时再覆盖
# ============================================================
execute in pubb:arena run worldborder center 0 0
execute in pubb:arena run worldborder set 100000
execute in bridge:arena run worldborder center 0 0
execute in bridge:arena run worldborder set 100000
execute in colorparty:arena run worldborder center 0 0
execute in colorparty:arena run worldborder set 100000

# 时间与天气：保持自然——各维度有自己的时钟，昼夜自己走；天气用全服共享的那一份随机
