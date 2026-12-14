# 宏：把世界边界中心设到 $(x), $(z)
# 用宏而不是 at @s，是为了绕开"实体位置没刷新"的问题
$execute in pubb:arena run worldborder center $(x) $(z)
