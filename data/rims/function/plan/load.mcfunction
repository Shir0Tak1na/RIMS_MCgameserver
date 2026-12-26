# ============================================================
# 通用开场计划管理器（rims:plan）—— 初始化
#   七个玩法（pubb / bridge / colorparty / swon / fbo / pit / duel）的开场都走同一条流水线：
#       受理 admit → 备场 build → 倒计时 countdown → 入场 enter
#   互斥、时序、备场门禁、超时策略在这里统一管；玩法只实现自己那几段钩子。
#   设计说明：docs/开场计划管理器.md
# ============================================================
scoreboard objectives add rims_plan dummy "RIMS Plan"

# 钩子表：阶段 → 函数 id。每一项都必须有值，空缺的用 rims:plan/nop 顶。
# 注意：钩子必须是普通（非宏）函数，否则 _call 会因缺参整条失败。
data modify storage rims:plan hooks.pubb set value {admit:"pubb:plan/admit",build:"pubb:plan/build",countdown_start:"pubb:plan/countdown_start",countdown_tick:"pubb:plan/countdown_tick",hold:"pubb:plan/hold",enter:"pubb:plan/enter",abort:"pubb:plan/abort"}
data modify storage rims:plan hooks.bridge set value {admit:"bridge:start_impl",build:"rims:plan/nop",countdown_start:"bridge:plan/countdown_start",countdown_tick:"bridge:game/countdown_tick",hold:"bridge:plan/hold",enter:"bridge:plan/enter",abort:"bridge:plan/abort"}
data modify storage rims:plan hooks.colorparty set value {admit:"colorparty:start_impl",build:"rims:plan/nop",countdown_start:"colorparty:game/to_countdown",countdown_tick:"colorparty:game/countdown_tick",hold:"colorparty:plan/hold",enter:"colorparty:plan/enter",abort:"colorparty:plan/abort"}
data modify storage rims:plan hooks.swon set value {admit:"swon:plan/admit",build:"swon:plan/build",countdown_start:"swon:plan/countdown_start",countdown_tick:"swon:lobby/tick",hold:"swon:plan/hold",enter:"swon:lobby/finish",abort:"swon:lobby/cancel"}
data modify storage rims:plan hooks.fbo set value {admit:"fbo:plan/admit",build:"fbo:plan/build",countdown_start:"fbo:plan/countdown_start",countdown_tick:"fbo:plan/countdown_tick",hold:"fbo:plan/hold",enter:"fbo:plan/enter",abort:"fbo:plan/abort"}
data modify storage rims:plan hooks.pit set value {admit:"rims:plan/nop",build:"pit:plan/build",countdown_start:"pit:plan/countdown_start",countdown_tick:"pit:plan/countdown_tick",hold:"rims:plan/nop",enter:"pit:plan/enter",abort:"pit:plan/abort"}
data modify storage rims:plan hooks.duel set value {admit:"duel:plan/admit",build:"duel:plan/build",countdown_start:"duel:plan/countdown_start",countdown_tick:"duel:plan/countdown_tick",hold:"duel:plan/hold",enter:"duel:plan/enter",abort:"duel:plan/abort"}

# /reload 后计划槽一律归零：旧排程 / 旧回调不能把新会话拉回上一局的半截流程
function rims:plan/free
scoreboard players set plan_last_game rims_plan 0
scoreboard players set plan_last_result rims_plan 0
scoreboard players set plan_game rims_plan 0
scoreboard players set plan_mode rims_plan 0
scoreboard players set plan_parallel rims_plan 0
scoreboard players set plan_ticks rims_plan 0
scoreboard players set plan_hold_max rims_plan 0
scoreboard players set #busy rims_plan 0
scoreboard players set #busy_id rims_plan 0
scoreboard players set plan_age rims_plan 0
scoreboard players set plan_last_phase rims_plan 0
scoreboard players set req_game rims_plan 0
scoreboard players set req_mode rims_plan 0
scoreboard players set req_parallel rims_plan 0
scoreboard players set req_ticks rims_plan 0
scoreboard players set req_hold_max rims_plan 0
scoreboard players set req_force rims_plan 0
