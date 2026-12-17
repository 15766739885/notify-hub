function summarize(rows, start, duration){
  const bins=Array.from({length:24},()=>[0,0,0,0]);
  const byChannel={EMAIL:0,IN_APP:0,SMS:0,WECOM:0};
  let total=0,success=0,retries=0,dead=0;
  for(const m of rows){
    if(m.created<start)break;
    if(m.created>=start+duration)continue;
    const b=bins[Math.min(23,Math.floor((m.created-start)*24/duration))];
    total++; b[0]++; byChannel[m.channel]++;
    if(m.status===2){success++;b[1]++}
    if(m.retry>0){retries++;b[2]++}
    if(m.status===4){dead++;b[3]++}
  }
  return {total,success,retries,dead,bins,byChannel,values:[total,total?100*success/total:0,retries,dead]};
}
function spark(bins,i){
  const series=bins.map(b=>i===1?b[1]/(b[0]||1):b[i]);
  const v=series.map((n,j)=>(2*n+(series[j-1]??n)+(series[j+1]??n))/4);
  const min=Math.min(...v),span=Math.max(...v)-min||1;
  const y=v.map(n=>48-40*(n-min)/span);
  let d='M0 '+y[0];
  for(let j=1;j<y.length;j++){
    const x=120*j/(y.length-1);
    d+=' C'+(x-3)+' '+y[j-1]+' '+(x-3)+' '+y[j]+' '+x+' '+y[j];
  }
  return d;
}

export { summarize, spark };
