function pit:load
data modify storage pit:shop req set value {item:"minecraft:golden_apple",price:"price_gapple",count:1,label:"金苹果 ×1"}
function pit:shop/buy with storage pit:shop req
