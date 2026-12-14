# ============================================================
# 场地维度的世界边界（每个维度各一份，互不影响；overworld 不在这里动）
# 由 rims:load 调用
# 初始一律 100000：远到看不见蓝色边界墙；玩法自己需要缩圈时再覆盖
# ============================================================
execute in pubb:arena run worldborder center 0 0
execute in pubb:arena run worldborder set 100000
execute in bridge:arena run worldborder center 0 0
execute in bridge:arena run worldborder set 100000
execute in colorparty:arena run worldborder center 0 0
execute in colorparty:arena run worldborder set 100000

# 时间与天气：三个维度固定正午、不下雨
function rims:dim/clock_set
function rims:dim/clock_pause
function rims:dim/weather
