# 入场时才启用世界边界
# 准备区/建图期间保持 10000000，避免边界外区块被暂停刷新
execute in pubb:arena run worldborder set 479
execute in pubb:arena run worldborder damage buffer 0
execute in pubb:arena run worldborder damage amount 0.1
execute in pubb:arena run worldborder warning distance 1
execute in pubb:arena run worldborder warning time 3
