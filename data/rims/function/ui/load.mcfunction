# RIMS UI 侧栏所有权服务初始化（保留已注册的 default_sidebar，不覆盖正在运行的侧栏）
execute unless data storage rims:ui stack run data modify storage rims:ui stack set value []
