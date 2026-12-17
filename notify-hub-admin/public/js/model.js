const pages = [{name:'数据概览',icon:'grid'},{name:'发送消息',icon:'send'},{name:'消息记录',icon:'list'},{name:'死信管理',icon:'alert'}];
const channels = {
  EMAIL:{name:'邮件',icon:'mail',color:'#4073ff',hint:'例如 demo@example.com',sample:'demo@example.com',error:'SMTP 连接超时'},
  IN_APP:{name:'站内信',icon:'inbox',color:'#19bfa6',hint:'输入用户 ID',sample:'UID_10248',error:'站内信写入超时'},
  SMS:{name:'短信',icon:'phone',color:'#ffad42',hint:'输入 11 位手机号',sample:'13900000000',error:'短信网关限流'},
  WECOM:{name:'企业微信',icon:'chat',color:'#8a73f7',hint:'输入成员或群组标识',sample:'ops_group',error:'企业微信接口超时'}
};
const statuses = [
  {name:'待发送',color:'var(--muted)'},{name:'发送中',color:'var(--blue)'},{name:'成功',color:'var(--mint)'},
  {name:'待重试',color:'var(--amber)'},{name:'死信',color:'var(--red)'}
];
const sources = {order:'订单系统',account:'用户中心',ops:'运维平台',crm:'客户管理',office:'协同办公',console:'管理控制台'};
const windows = [
  {label:'近 24 小时',hours:24,compare:'较上期',prev:'前 24 小时'},
  {label:'近 12 小时',hours:12,compare:'较上期',prev:'前 12 小时'},
  {label:'近 6 小时',hours:6,compare:'较上期',prev:'前 6 小时'}
];
const pad = n=>String(n).padStart(2,'0');
const fmt = n=>n.toLocaleString('en-US');
function time(t){const d=new Date(t);return [d.getHours(),d.getMinutes(),d.getSeconds()].map(pad).join(':')}
function stamp(t){const d=new Date(t);return d.getFullYear()+'-'+pad(d.getMonth()+1)+'-'+pad(d.getDate())+' '+time(t)}
const reason = m=>channels[m.channel].error;
const hour=3600000;
const emptyFilter=()=>({text:'',system:'',channel:'',status:'',period:-1});
const emptyForm=()=>({receiver:'',title:'',content:'',channel:'EMAIL',failure:false});

export { pages, channels, statuses, sources, windows, fmt, time, stamp, reason, hour, emptyFilter, emptyForm };
