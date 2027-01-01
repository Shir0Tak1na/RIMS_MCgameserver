# ============================================================
# R.I.M.S. 框架层 —— /reload 入口
#   rims:load   公共环境初始化 + 分发到各玩法命名空间
#   rims:tick   每 tick 分发
# 玩法本体：pubb:（大逃杀） / bridge:（战桥） / colorparty:（色盲派对） / swon:（天弃之子） / fbo:（Force Back Others） / pit:（天坑） / duel:（单挑）
# 通用层：trace:（伤害追溯，跨玩法复用）
# 通用工具：rims:util/*
# ============================================================
# 单条 /fill、/clone 的方块上限。mapgen 一次要清 240x255x240（约 1470 万格），
# 默认 32768 会让整条命令静默失败，所以开局先把上限抬上去。
# 26.3 起这条规则改名了：旧 id commandModificationBlockLimit 已经不认，写了会让整个 load 函数解析失败
gamerule max_block_modifications 20000000

# 载入播报
tellraw @a {"text": "using /function pubb:en_intro or pubb:jp_intro to read different languages.","color": "#f1ff52"}

tellraw @a {"text": "由RIMS Studios提供技术支持和更新.", "color": "#f2a4e5","italic":false}
tellraw @a {"text": "主要用于实现Minecraft的小游戏系统即插即用.", "color": "#4f8277"}
tellraw @a {"text": "反馈邮箱3090454831@qq.com", "color": "white"}

tellraw @a {"text": "The R.I.M.S. has loaded.", "color": "#95ffe9","bold":true}
tellraw @a {"text": "域栊™集成处理程式 已就绪.", "color": "#95ffe9","bold":false}
tellraw @a {"text": "R.I.M.S. 準備完了.", "color": "#95ffe9", "bold": true}
tellraw @a {"text": "当前版本Latest,ver0.9.1+20261228-233318","color": "#1fffa5"}

# 通用开场计划管理器：计分板 + 钩子表（PUBB/战桥/色盲派对/天弃之子/FBO/单挑 的报名开场接入这里；天坑独立随时进入）
# 跨玩法会话名册：记录玩家最后一次被哪个玩法以哪一局 session 正式登记，用来识别离线残留的旧身份标签。
scoreboard objectives add rims_roster dummy
function rims:plan/load

# 通用报名/候场服务（PUBB/战桥/色盲派对/天弃之子/FBO 全部复用这里；天坑不参与报名）
function rims:signup/load

# 通用 UI 侧栏所有权服务
function rims:ui/load

# 通用 gamerule 原值快照与所有权服务
function rims:gamerule/load

# 通用自定义物品栏布局服务（战桥 / Duel 等共用）
function rims:layout/load

# 音乐播放：计分板 + 先停一遍上一轮残留
function rims:music/load

# 场地维度的世界边界（pubb:arena / bridge:arena / colorparty:arena）
function rims:dim/init

# 通用层：伤害追溯（跨玩法复用；trace:cfg 先写默认值，各玩法在自己的 load 里覆盖）
function trace:load
function trace:cfg

# 天弃之子：初始化配置并设定 swon:arena 的空闲边界
function swon:load
function swon:dim/init

# Force Back Others：初始化计分板与默认配置
function fbo:load

# Duel 单挑：初始化计分板、配置与 duel:arena 边界
function duel:load
function duel:dim/init

# 各玩法的适配层必须在 trace:cfg 之后写，否则会被上面的默认值覆盖。
# pubb 的写在 pubb:load 里（它在下面，顺序天然正确）；bridge:load 自己挂在 load.json 上、比这里早，所以只能在这儿补
function bridge:trace_adapt/load

# 分发：大逃杀（PUBB）
function pubb:load

# FBO /reload 状态恢复与孤立备场/报名清理（需在 rims:ui/load 与 pubb:load 之后执行）
function fbo:on_reload

# Duel /reload 恢复与孤立报名清理
function duel:on_reload

# trace:data cfg 全局共享；reload 时按仍在运行的玩法恢复最后配置
execute if score #state swon_state matches 1..4 run function swon:trace_adapt/load
