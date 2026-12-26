# 通用大厅倒数条（由 rims:plan/begin_countdown 开始，五报名玩法共用同一条）
# 样式/颜色/文本格式与旧 SWON 报名条一致：蓝色进度、aqua 文本，逐 tick 刷新剩余时间与报名人数
bossbar remove rims:lobby
bossbar add rims:lobby {"text":"报名大厅","color":"aqua","bold":true}
bossbar set rims:lobby style progress
bossbar set rims:lobby color blue
bossbar set rims:lobby players @a
bossbar set rims:lobby visible true
