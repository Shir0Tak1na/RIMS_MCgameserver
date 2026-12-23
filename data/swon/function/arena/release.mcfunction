# 释放建图用的 forceload（225 个区块没必要常驻；区块卸载时会落盘，下次有人进场再按需加载）
execute in swon:arena run forceload remove 0 0 239 239
