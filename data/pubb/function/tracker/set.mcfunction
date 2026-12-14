execute if entity @a[limit=1,sort=nearest,distance=0.1..,tag=!eliminated] run function pubb:tracker/target
execute unless entity @a[limit=1,sort=nearest,distance=0.1..,tag=!eliminated] run function pubb:tracker/random
