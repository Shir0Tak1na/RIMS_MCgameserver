# ============================================================
# 场地维度的世界边界（每个维度各一份，互不影响；overworld 不在这里动）
# 由 rims:load 调用
# ============================================================
# PUBB：场地 240x240 居中在 0,0；开局的缩圈从 479 开始，这里留够余量
execute in pubb:arena run worldborder center 0 0
execute in pubb:arena run worldborder set 512
# 战桥：场地 37x113 居中在 0,0，边界 ±200
execute in bridge:arena run worldborder center 0 0
execute in bridge:arena run worldborder set 400
# 色盲派对：场地 60x60 居中在 0,0，边界 ±64
execute in colorparty:arena run worldborder center 0 0
execute in colorparty:arena run worldborder set 128
