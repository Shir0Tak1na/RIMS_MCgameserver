# RIMS UI 侧栏所有权服务初始化（空闲时不强制占用侧栏，移除遗留的 default_sidebar）
execute unless data storage rims:ui stack run data modify storage rims:ui stack set value []
data remove storage rims:ui default_sidebar
