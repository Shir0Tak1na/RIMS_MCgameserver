# 幂等释放本玩法的侧栏所有权，不碰其他玩法的侧栏。
data modify storage rims:ui req set value {owner:"pit"}
function rims:ui/sidebar/release with storage rims:ui req
