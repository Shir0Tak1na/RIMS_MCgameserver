execute store result score #old_immediate swon_tmp run gamerule immediate_respawn
gamerule immediate_respawn true
execute as @a[tag=swon_eliminated,sort=random,limit=1] run function swon:player/revive_candidate
