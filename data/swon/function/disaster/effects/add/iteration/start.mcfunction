data modify storage swon:runtime iteration.parent set from storage swon:runtime current
# 额外主刑只与「迭代」本身同寿命；竞技模式也不能在迭代结束后永久留下第二条主刑
data modify storage swon:runtime roll set value {max:11,cat:"main",expires:1}
data modify storage swon:runtime roll.expires set from storage swon:runtime current.expires
function swon:disaster/plan/choose with storage swon:runtime roll
data modify storage swon:runtime iteration.entry set from storage swon:runtime entry
# 先按标准入口补 name/lvl/ab_hit，再把完整参数交给迭代激活宏
data modify storage swon:runtime current set from storage swon:runtime iteration.entry
function swon:disaster/activate/prepare
function swon:disaster/activate/iteration_entry with storage swon:runtime current
