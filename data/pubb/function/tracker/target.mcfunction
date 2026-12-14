execute in pubb:arena run execute store result storage pubb:tracker x int 1 run data get entity @a[limit=1,sort=nearest,distance=0.1..,tag=!eliminated] Pos[0]
execute in pubb:arena run execute store result storage pubb:tracker y int 1 run data get entity @a[limit=1,sort=nearest,distance=0.1..,tag=!eliminated] Pos[1]
execute in pubb:arena run execute store result storage pubb:tracker z int 1 run data get entity @a[limit=1,sort=nearest,distance=0.1..,tag=!eliminated] Pos[2]
function pubb:tracker/apply with storage pubb:tracker
