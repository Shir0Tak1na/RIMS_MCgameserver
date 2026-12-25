# 备场钩子：天坑同步重建场地并建立会话（session/begin 内部调 session/activate）；
# 无异步建图，完成后立即向计划报告就绪，由计划管理器随即推进入场。
function pit:session/begin
function rims:plan/ready
