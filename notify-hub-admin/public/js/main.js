import { registerComponents } from './components.js';
import { pages, channels, statuses, sources, windows, fmt, time, stamp, reason, hour, emptyFilter, emptyForm } from './model.js';
import { summarize, spark } from './dashboard.js';
import { authenticate, demoRows, history, createMessage, deliver, replayMessage } from './mock.js';

function launch(){
  const {ref,shallowRef,computed,watch,onMounted,onUnmounted,triggerRef}=Vue;
  const toast=ElementPlus.ElMessage;
  const app=Vue.createApp({
    template:'#console',
    setup(){
      const logged=ref(true),account=ref('admin'),password=ref(''),dark=ref(false);
      const compact=ref(false),expanded=ref(false),page=ref(0),pageNo=ref(1),range=ref(0);
      const chart=ref(null),hover=ref(''),showLines=ref([true,true]);
      const drawer=ref(false),selected=ref(null),filter=ref(emptyFilter()),form=ref(emptyForm());
      const now=ref(Date.now()),rows=shallowRef(demoRows(now.value));
      const deadCount=computed(()=>rows.value.reduce((n,m)=>n+(m.status===4),0));
      const duration=computed(()=>windows[range.value].hours*hour);
      const stats=computed(()=>summarize(rows.value,now.value+1-duration.value,duration.value));
      const prev=computed(()=>summarize(rows.value,now.value+1-2*duration.value,duration.value));
      const periods=computed(()=>[windows[range.value].label,windows[range.value].prev]);
      const cards=computed(()=>[
        ['消息总量','send','#386cff'],['投递成功率','success','#11b58e'],
        ['重试消息','retry','#f6a023'],['死信消息','fail','#f26171']
      ].map(([name,icon,color],i)=>{
        const v=stats.value.values[i], old=prev.value.values[i], delta=v-old;
        const diff=i===1?Math.abs(delta).toFixed(2)+' 个百分点':old?(Math.abs(delta)/old*100).toFixed(1)+'%':fmt(v);
        return {name,icon,color,value:i===1?v.toFixed(2)+'%':fmt(v),change:delta?diff:'持平',
          arrow:!delta?'':delta>0?'rise':'fall',tone:!delta?'var(--muted)':(delta>0)===(i<2)?'var(--mint)':'var(--red)',
          path:spark(stats.value.bins,i)};
      }));
      const slices=computed(()=>{
        let start=0;
        return Object.entries(channels).map(([id,c])=>{
          const fraction=100*stats.value.byChannel[id]/(stats.value.total||1);
          const slice={...c,id,start:start+.35,dash:Math.max(0,fraction-.7),pct:fraction.toFixed(1)};
          start+=fraction;
          return slice;
        });
      });
      const filtered=computed(()=>{
        const f=filter.value,q=f.text.toLowerCase();
        const since=f.period===-1?0:now.value-windows[f.period].hours*hour;
        return rows.value.filter(m=>m.created>=since && (page.value!==3||m.status===4) &&
          (!f.channel||f.channel===m.channel) && (!f.system||f.system===m.bizSystem) &&
          (f.status===''||m.status===f.status) &&
          (!q||[m.title,m.messageId,m.receiver].some(v=>v.toLowerCase().includes(q))));
      });
      const visible=computed(()=>page.value===0?rows.value.slice(0,6):filtered.value.slice((pageNo.value-1)*10,pageNo.value*10));
      watch(filter,()=>pageNo.value=1,{deep:true});
      function reset(){filter.value=emptyFilter();pageNo.value=1}
      function go(i){
        page.value=i;drawer.value=false;expanded.value=false;hover.value='';reset();
        document.title=pages[i].name+' · NotifyHub';
        window.scrollTo(0,0);
      }
      function openChannel(id){go(2);filter.value.channel=id;filter.value.period=range.value}
      function login(){
        if(!authenticate(account.value,password.value))return toast.error('演示账号和密码均为 admin');
        logged.value=true;password.value='';go(0);
      }
      function logout(){go(0);logged.value=false;form.value=emptyForm();selected.value=null}
      function toggleTheme(){
        dark.value=!dark.value;
        document.documentElement.classList.toggle('dark',dark.value);
      }
      function toggleNav(){
        if(matchMedia('(max-width:1000px)').matches) expanded.value=!expanded.value;
        else compact.value=!compact.value;
      }
      function refresh(){now.value=Date.now();toast.success('演示数据已刷新')}
      function choose(id){if(id!==form.value.channel){form.value.channel=id;form.value.receiver=''}}
      function example(){
        Object.assign(form.value,{receiver:channels[form.value.channel].sample,title:'每日投递报告已生成',content:'昨日的消息投递报告已生成，请登录 NotifyHub 查看各渠道投递情况。'});
      }
      function inspect(m){selected.value=m;drawer.value=true}
      const attempts=computed(()=>selected.value?history(selected.value):[]);
      function update(m){
        now.value=Date.now();triggerRef(rows);
        if(selected.value?.id===m.id)selected.value={...m};
        pageNo.value=Math.min(pageNo.value,Math.max(1,Math.ceil(filtered.value.length/10)));
      }
      function send(){
        const f=form.value;
        if(!f.title.trim()||!f.content.trim()||!f.receiver)return toast.warning('请完整填写消息信息');
        const m = createMessage(rows.value, f);
        form.value = emptyForm();
        go(2);
        update(m);
        inspect(m);
        deliver(m, f.failure, update, notify);
      }
      async function replay(item){
        const m=rows.value.find(r=>r.id===item.id);
        if(!m||m.status!==4)return;
        try{
          await ElementPlus.ElMessageBox.confirm('将重新投递「'+m.title+'」，仅在当前页面模拟发送。','重放死信',
            {confirmButtonText:'确认重放',cancelButtonText:'取消',type:'warning'});
        }catch{return}
        if(m.status!==4)return;
        replayMessage(m, update, notify);
      }
      function notify(result) {
        if (logged.value) toast(result);
      }

      // Chart lifecycle follows the conditional overview, including sidebar resizes.
      let plot,observer;
      function toggleLine(i){
        if(showLines.value[i]&&!showLines.value[1-i])showLines.value[1-i]=true;
        showLines.value[i]=!showLines.value[i];
      }
      function render(){
        if(!plot)return;
        const css=getComputedStyle(document.documentElement);
        const color=k=>css.getPropertyValue('--'+k).trim();
        const labels=stats.value.bins.map((_,i)=>time(now.value-duration.value*(23-i)/24).slice(0,5));
        plot.setOption({
          animationDuration:350,animation:!matchMedia('(prefers-reduced-motion: reduce)').matches,
          grid:{left:18,right:26,top:20,bottom:17,containLabel:true},
          tooltip:{trigger:'axis',confine:true,backgroundColor:color('paper'),borderColor:color('border'),textStyle:{color:color('ink'),fontSize:12},axisPointer:{lineStyle:{color:'#a1b4d4',type:'dashed'}}},
          xAxis:{type:'category',boundaryGap:false,data:labels,axisTick:{show:false},axisLine:{show:false},
            axisLabel:{color:color('muted'),fontSize:11,margin:16,interval:plot.getWidth()<480?5:3,showMaxLabel:true}},
          yAxis:{type:'value',min:0,splitNumber:4,axisLabel:{color:color('muted'),fontSize:11,margin:12},splitLine:{lineStyle:{color:color('border'),type:'dashed'}}},
          series:[stats.value,prev.value].map((s,i)=>{
            const line=i?'#17bfa4':'#396bff';
            return {name:periods.value[i],type:'line',smooth:.36,smoothMonotone:'x',symbol:'circle',symbolSize:7,showSymbol:false,
              itemStyle:{color:line,borderColor:color('paper'),borderWidth:2},lineStyle:{width:2.6,color:line},
              areaStyle:{color:new echarts.graphic.LinearGradient(0,0,0,1,[{offset:0,color:line+(i?'30':'50')},{offset:1,color:line+'02'}])},
              data:showLines.value[i]?s.bins.map(b=>b[0]):[]}
          })
        },true);
      }
      function dispose(){observer?.disconnect();plot?.dispose();plot=null}
      function mount(){
        dispose();
        if(!chart.value)return;
        plot=echarts.init(chart.value,null,{renderer:'svg'});
        render();
        observer=new ResizeObserver(()=>{if(plot){plot.resize();render()}});
        observer.observe(chart.value);
      }
      onMounted(mount);onUnmounted(dispose);
      watch([page,logged],mount,{flush:'post'});
      watch([stats,dark,showLines],render,{deep:true,flush:'post'});
      return {pages,windows,channels,sources,statuses,logged,login,account,password,logout,expanded,compact,toggleNav,dark,toggleTheme,
        page,go,range,fmt,time,stamp,now,refresh,deadCount,cards,slices,stats,chart,hover,periods,showLines,toggleLine,openChannel,
        filtered,visible,filter,pageNo,reset,drawer,selected,inspect,attempts,reason,replay,form,choose,example,send};
    }
  });
  registerComponents(app, statuses);
  app.use(ElementPlus);
  app.mount('#app');
}
if(window.Vue&&window.ElementPlus&&window.echarts)launch();
else document.querySelector('#app p').textContent='前端资源加载失败，请检查网络或 CDN 后刷新页面。';
