$data modify storage generic:data arg.entity set value {id:$(id),nbt:$(nbt)}

function rims:util/get_direction_vector

data modify storage generic:data arg.entity.nbt.Motion set from storage generic:data output.direction_vector

function rims:util/summon/default with storage generic:data arg.entity
