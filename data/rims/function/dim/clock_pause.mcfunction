# 暂停三个场地维度的时钟，让太阳停在正午不动
# （单独一个文件：万一某个版本不支持 time pause，只会这一个函数加载失败，不影响上面的 set）
execute in pubb:arena run time pause
execute in bridge:arena run time pause
execute in colorparty:arena run time pause
