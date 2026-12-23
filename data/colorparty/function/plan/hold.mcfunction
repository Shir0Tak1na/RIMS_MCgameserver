# 倒计时已归零但场地仍未就绪（正常流程不会走到；parallel=0 时先 ready 才开始倒计时）
execute if score plan_hold rims_plan matches 1 run tellraw @a {"text":"[色盲派对] 场地还没有就绪，继续等待…","color":"yellow"}
