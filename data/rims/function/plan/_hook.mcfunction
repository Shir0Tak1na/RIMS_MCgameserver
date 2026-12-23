# （macro）按 job.h 取当前玩法的阶段函数，再转交 _call
# job.h = admit / build / countdown_start / countdown_tick / hold / enter / abort
$data modify storage rims:plan req.f set from storage rims:plan cur.$(h)
function rims:plan/_call with storage rims:plan req
