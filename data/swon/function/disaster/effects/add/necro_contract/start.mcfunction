# necro_contract 期间经 rims:gamerule 申请 immediate_respawn；若本局已由 swon 持有则不会覆盖服主原快照。
data modify storage rims:gr req set value {rule:"immediate_respawn",owner:"swon_necro",val:"true"}
function rims:gamerule/acquire with storage rims:gr req
execute as @a[tag=swon_eliminated,sort=random,limit=1] run function swon:player/promote_eliminated
