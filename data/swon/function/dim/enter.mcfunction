# 参赛者入场：把人从主世界等待区送进 swon:arena
# 只作用于报名过的人（swon_participant）；没报名的人留在原地，与 PUBB/战桥/派对一致。
# 落点、个人重生点由 dim/enter_one 负责；边界留给 swon:game/start 按阶段设。
# 用法：/function swon:dim/enter（swon:start 发车时会自动先调它）
# 中心还没有场地图时先铺一层临时落脚台（dim/build_pad），否则人会被送进虚空。
function swon:dim/build_pad
execute as @a[tag=swon_participant] run function swon:dim/enter_one
