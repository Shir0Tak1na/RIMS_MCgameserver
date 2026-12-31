# 已淘汰者被死灵契约选中为返场候选：名册计数从「已淘汰」转到「返场候选」。
scoreboard players remove #elim swon_tmp 1
scoreboard players add #pending swon_tmp 1
function swon:player/revive_candidate
