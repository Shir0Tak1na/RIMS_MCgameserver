execute store result storage rims:tracker x int 1 run data get entity @a[limit=1,sort=nearest,distance=0.1..,tag=!eliminated] Pos[0]
execute store result storage rims:tracker y int 1 run data get entity @a[limit=1,sort=nearest,distance=0.1..,tag=!eliminated] Pos[1]
execute store result storage rims:tracker z int 1 run data get entity @a[limit=1,sort=nearest,distance=0.1..,tag=!eliminated] Pos[2]
function rims:tracker/apply with storage rims:tracker
