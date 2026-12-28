function pit:load
data modify storage pit:shop req set value {item:"minecraft:cooked_beef",price:"price_steak",count:4,label:"牛排 ×4"}
function pit:shop/buy with storage pit:shop req
