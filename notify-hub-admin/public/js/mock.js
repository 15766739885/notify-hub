import { hour } from './model.js';

const topics=[
  ['order','订单支付成功通知','ORDER_PAID','您的订单已支付成功，可前往订单中心查看配送进度。'],
  ['account','新设备登录提醒','LOGIN_NOTICE','您的账号刚刚在一台新设备上登录，请确认此次操作。'],
  ['ops','服务器负载告警','CPU_ALERT','监控节点的 CPU 使用率持续超过阈值，请及时排查。'],
  ['crm','客户跟进提醒','FOLLOW_UP','今天有新的回访任务，请前往客户管理系统查看。'],
  ['account','用户注册验证码','SIGN_UP','您的演示验证码为 123456，5 分钟内有效。'],
  ['office','审批流程已完成','APPROVED','您的报销申请已通过审核，详情请查看审批记录。'],
  ['order','退款申请处理结果','REFUND','退款已受理，请关注原支付渠道的到账通知。'],
  ['ops','定时任务执行报告','JOB_NOTICE','每日备份任务已完成，运行日志已归档。']
];

// The mock store is in memory only. Rows use the internal id for details and replay.
export function demoRows(now){
  const rows=[];
  const volumes=[
    [380,298,310,180,132,148,235,396,741,610,835,752,458,550,946,808,652,687,463,410,790,998,785,891],
    [224,242,166,103,91,101,159,315,510,430,659,528,326,354,694,595,464,488,330,288,561,724,650,710]
  ];
  const first=['EMAIL','IN_APP','WECOM','EMAIL','SMS','IN_APP','EMAIL','WECOM'];
  const names=['li.ming','chen.yu','zhang.wei','wang.lin','xu.jie','lin.jia'];
  let seed=4319;
  const random=()=>((seed=seed*16807%2147483647)/2147483647);
  for(let day=0;day<2;day++){
    let n=0;
    for(let bucket=23;bucket>=0;bucket--){
      const count=volumes[day][bucket];
      for(let k=0;k<count;k++,n++){
        const id=30000-rows.length;
        const created=now-((day*24+23-bucket)+(k+.65)/count)*hour;
        const v=random();
        const channel=first[n] || (v<.438?'EMAIL':v<.75?'IN_APP':v<.91?'SMS':'WECOM');
        const [bizSystem,title,bizType,content]=topics[n<8?n:Math.floor(random()*topics.length)];
        const receiver={EMAIL:names[n%6]+'@example.com',IN_APP:'UID_'+id,SMS:'138****'+id%10000,WECOM:['运维告警群','客户服务群','项目协作群'][n%3]}[channel];
        const dead=n%(day?685:1100)===37;
        const status=dead?4:day===0&&n===2?3:day===0&&n===5?1:day===0&&n===7?0:2;
        const retry=dead ? 3 : (status===2 && n>20 && random() < (day ? .022 : .014) ? 1+(n%2) : 0);
        rows.push({id,created,channel,messageId:bizSystem+'-'+id,bizSystem,bizType,title,content,receiver,status,retry});
      }
    }
  }
  return rows;
}

export function history(m){
  if(m.log)return m.log;
  const count=m.status<2?0:m.retry+1;
  return Array.from({length:count},(_,i)=>({
    name:i?'第 '+i+' 次重试':'首次投递',at:m.created+i*30000,ok:i===count-1&&m.status===2,ms:36+(m.id+i)%118
  }));
}

export function authenticate(account, password) {
  return account === 'admin' && password === 'admin';
}

export function createMessage(rows, form) {
  const created = Date.now();
  const id = (rows[0]?.id ?? 0) + 1;
  const message = {
    id, created, bizSystem: 'console', bizType: 'TEST_MESSAGE',
    messageId: 'test-' + created + '-' + id,
    channel: form.channel, receiver: form.receiver,
    title: form.title.trim(), content: form.content,
    status: 0, retry: 0, log: []
  };
  rows.unshift(message);
  return message;
}

// Accelerated local delivery simulation. Never contacts a message channel.
export function deliver(message, fail, update, notify, replaying = false) {
  function attempt(number) {
    message.retry = number;
    message.status = 1;
    update(message);
    setTimeout(() => {
      const name = replaying ? '手动重放' : number ? '第 ' + number + ' 次重试' : '首次投递';
      message.log.push({ name, at: Date.now(), ok: !fail, ms: 180 });
      message.status = !fail ? 2 : number === 3 ? 4 : 3;
      update(message);
      if (message.status === 3) {
        setTimeout(() => attempt(number + 1), 450);
        return;
      }
      notify({
        type: fail ? 'warning' : 'success',
        message: fail ? '模拟重试已达上限，消息已转入死信' : replaying ? '模拟重放成功' : '模拟投递成功'
      });
    }, 180);
  }
  setTimeout(() => attempt(0), 250);
}

export function replayMessage(message, update, notify) {
  if (message.status !== 4) return;
  message.log = history(message);
  message.status = 0;
  message.retry = 0;
  update(message);
  deliver(message, false, update, notify, true);
}
