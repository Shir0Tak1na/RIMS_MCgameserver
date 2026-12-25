kill @e[tag=swon_carnival_drop]
# 投掷型滞留/喷溅药水落地生成的 area_effect_cloud 不会继承抛射物的 Tags（原 kill 清不到，可残留 ~600t 跨阶段）
execute in swon:arena run kill @e[type=minecraft:area_effect_cloud,distance=0..]
team remove swon_carnival
