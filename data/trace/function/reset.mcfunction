# 开局清零：本局累计 / 交锋 / 血量快照 / 面板参数
scoreboard players reset @a trace_hp
scoreboard players reset @a trace_ab
scoreboard players reset @a trace_pend
scoreboard players reset @a trace_cause
scoreboard players reset @a trace_kind
scoreboard players reset @a trace_byp
scoreboard players reset @a trace_pendab
scoreboard players reset @a trace_last
scoreboard players reset @a trace_out
scoreboard players reset @a trace_in
scoreboard players reset @a trace_hits
scoreboard players reset @a trace_opp
scoreboard players reset @a trace_oo
scoreboard players reset @a trace_oi
scoreboard players reset @a trace_oh
# 受伤窗口与一次性攻击者：新一局第一次受击不能沿用上一局的归因
scoreboard players reset @a trace_win
scoreboard players reset @a trace_att
# 全局键复位：调用方漏写 #killer 时，不能把上一局/上一次的击杀者带进来
scoreboard players set #killer trace_vals 0
scoreboard players set #pa trace_vals 0
scoreboard players set #pb trace_vals 0
scoreboard players set #abs_use trace_vals 0
data modify storage trace:data ctx.weapon set value "空手"
data modify storage trace:data ctx.rs set value "无"
# last 先摆成完整形状：第一次伤害之前 /trigger trace_panel set 2 也不会因缺键整条失败
data modify storage trace:data last set value {dmgi:0,dmgt:0,expi:0,expt:0,effi:0,efft:0,atki:0,atkt:0,basi:0,bast:0,wepi:0,wept:0,ingi:0,ingt:0,stri:0,strt:0,othi:0,otht:0,armi:0,armt:0,toui:0,tout:0,absi:0,abst:0,prdi:0,prdt:0,difi:0,dift:0,rawi:0,rawt:0,kdmi:0,kdmt:0,b2ai:0,b2at:0,a2bi:0,a2bt:0,outi:0,outt:0,nini:0,nint:0,redi:0,redt:0,pcti:0,pctt:0,flpi:0,flpt:0,pa:0,pb:0,b2an:0,a2bn:0,p:"last",atkparts:["—"],defparts:["—"],dsg:"+",wp:"空手",rs:"无",cause:"未知",kind:"未知"}
