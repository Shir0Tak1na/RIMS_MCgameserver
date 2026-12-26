function pit:load
data modify storage pit:shop req set value {item:"minecraft:arrow",price:"price_arrows",count:16,label:"箭 ×16"}
function pit:shop/buy with storage pit:shop req
