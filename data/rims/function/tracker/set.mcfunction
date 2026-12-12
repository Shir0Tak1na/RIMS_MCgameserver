execute if entity @a[limit=1,sort=nearest,distance=0.1..,tag=!eliminated] run function rims:tracker/target
execute unless entity @a[limit=1,sort=nearest,distance=0.1..,tag=!eliminated] run function rims:tracker/random
