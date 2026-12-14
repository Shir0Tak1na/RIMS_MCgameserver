# ============================================================
# R.I.M.S. 框架层 —— /reload 入口
#   rims:load   公共环境初始化 + 分发到各玩法命名空间
#   rims:tick   每 tick 分发
# 玩法本体：pubb:（大逃杀） / bridge:（战桥） / colorparty:（色盲派对）
# 通用工具：rims:util/*
# ============================================================
# 单条 /fill、/clone 的方块上限。mapgen 一次要清 240x255x240（约 1470 万格），
# 默认 32768 会让整条命令静默失败，所以开局先把上限抬上去。
# 26.3 起这条规则改名了：旧 id commandModificationBlockLimit 已经不认，写了会让整个 load 函数解析失败
gamerule max_block_modifications 20000000

# 载入播报
tellraw @a {"text": "using /function pubb:en_intro or pubb:jp_intro to read different languages.","color": "#f1ff52"}

tellraw @a {"text": "由凌泷泷和 dsh 提供技术支持和更新.", "color": "#f2a4e5","italic":false}
tellraw @a {"text": "主要用于实现Minecraft的小游戏系统即插即用.", "color": "#4f8277"}
tellraw @a {"text": "反馈邮箱3090454831@qq.com", "color": "white"}

tellraw @a {"text": "The R.I.M.S. has loaded.", "color": "#95ffe9","bold":true}
tellraw @a {"text": "域栊™集成处理程式 已就绪.", "color": "#95ffe9","bold":false}
tellraw @a {"text": "R.I.M.S. 準備完了.", "color": "#95ffe9", "bold": true}
tellraw @a {"text": "当前版本Latest,2026/12/15,ver0.7.11","color": "#1fffa5"}

# 场地维度的世界边界（pubb:arena / bridge:arena / colorparty:arena）
function rims:dim/init

# 分发：大逃杀（PUBB）
function pubb:load
