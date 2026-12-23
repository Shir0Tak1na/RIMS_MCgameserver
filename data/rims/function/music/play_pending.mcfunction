# 延迟播放：入场（换维度）后客户端会停一次音，等 4t 再放，避免刚播就被清掉
# 由 cue 函数写入 rims:music pending.id 后 schedule 调用
execute if data storage rims:music pending.id run function rims:music/play with storage rims:music pending
execute if data storage rims:music pending.id run data remove storage rims:music pending.id
