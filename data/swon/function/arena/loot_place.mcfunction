# 与 PUBB 地面物资一致：把根战利品表挂在容器上，首次打开时生成该品质的完整物资
$execute in swon:arena positioned $(x) 200 $(z) positioned over motion_blocking_no_leaves run setblock ~ ~ ~ minecraft:barrel{LootTable:"$(tbl)"}
