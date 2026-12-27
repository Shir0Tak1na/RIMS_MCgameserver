# /reload：大厅倒数条只属于进行中的开场计划，清掉上一轮可能残留的 BossBar
bossbar remove rims:lobby
# 兼容清理：旧版 PUBB 独立大厅条（phase_barwait）不再使用；旧存档/热重载可能残留，一并移除
bossbar remove phase_barwait
