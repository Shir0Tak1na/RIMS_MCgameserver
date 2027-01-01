# 只处理 pubb:arena 内当前存活的参赛者；选择器显式带维度/存活条件
execute in pubb:arena run execute as @a[tag=alive,distance=0..] at @s if dimension pubb:arena run function pubb:zone/damage/exposure
