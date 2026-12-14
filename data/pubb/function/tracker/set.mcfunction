execute in pubb:arena run execute if entity @a[limit=1,sort=nearest,distance=0.1..,tag=!eliminated] run function pubb:tracker/target
execute in pubb:arena run execute unless entity @a[limit=1,sort=nearest,distance=0.1..,tag=!eliminated] run function pubb:tracker/random
