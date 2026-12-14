# 宏：一次放置，结果写 mg_tmp（1=成功 / 0=失败）；重试入队由 step/retry 统一处理
$execute in pubb:arena run execute store success score mg_tmp mapgen run place template $(tpl) $(x) $(y) $(z) $(rot)
