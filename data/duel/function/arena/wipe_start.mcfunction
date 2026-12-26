# 启动 6×6 区块（x/z=-48..47, y=48..128）分 tick 清场（每 tick 4 段 = 12 层，共 7 tick ≈ 0.35 秒）
# 调用前设置 #wipe_cb duel_tmp：1=plan 备场（清完后建图并 ready），2=终局清理（清完后释放区块）
schedule clear duel:arena/wipe_step
execute in duel:arena run function duel:arena/reserve_chunks
scoreboard players set #wipe_active duel_tmp 1
scoreboard players set #wipe_y duel_tmp 48
function duel:arena/wipe_step
