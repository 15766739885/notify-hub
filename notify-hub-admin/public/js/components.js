const icons = {
  grid:'M3 3h7v7H3z M14 3h7v7h-7z M3 14h7v7H3z M14 14h7v7h-7z',
  send:'M3 10 21 3l-7 18-3.3-7.7L3 10Z M10.7 13.3 21 3',
  list:'M8 4h12v17H4V4h4 M9 2h6v4H9z M8 11h8 M8 15h6',
  alert:'M10.3 4.1a2 2 0 0 1 3.4 0l8 14A2 2 0 0 1 20 21H4a2 2 0 0 1-1.7-2.9Z M12 9v5 M12 17h.01',
  panel:'M3 4h18v16H3z M9 4v16 M13 9l3 3-3 3',
  right:'M9 6l6 6-6 6',down:'M6 9l6 6 6-6',
  moon:'M21 13A9 9 0 1 1 11 3a7.1 7.1 0 0 0 10 10Z',
  sun:'M16 12a4 4 0 1 1-8 0 4 4 0 1 1 8 0 M12 2v2m0 16v2M2 12h2m16 0h2M5 5l1.5 1.5m11 11L19 19M5 19l1.5-1.5m11-11L19 5',
  bell:'M12 3a6 6 0 0 0-6 6c0 6-3 6-3 8h18c0-2-3-2-3-8a6 6 0 0 0-6-6 M10 20a2.3 2.3 0 0 0 4 0',
  refresh:'M20 10a8.2 8.2 0 0 0-14-4L4 8 M4 3v5h5 M4 14a8.2 8.2 0 0 0 14 4l2-2 M20 21v-5h-5',
  calendar:'M5 5h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2 M7 3v4m10-4v4M3 10h18',
  mail:'M4 5h16q2 0 2 2v10q0 2-2 2H4q-2 0-2-2V7q0-2 2-2 M3 7l9 6 9-6',
  inbox:'M3 12 6 4h12l3 8v7H3z M3 12h5l2 3h4l2-3h5',
  chat:'M21 5v11q0 2-2 2H9l-5 3v-3q-2 0-2-2V6q0-2 2-2h15q2 0 2 1Z M7 9h9M7 13h5',
  phone:'M7 2h10q2 0 2 2v16q0 2-2 2H7q-2 0-2-2V4q0-2 2-2 M11 18h2',
  success:'M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0 M7.5 12l3 3 6-6',
  retry:'M3 11a9 9 0 1 1 2 7 M3 5v6h6 M12 7v5l3 2',
  fail:'M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0 M12 7v6m0 4h.01',
  rise:'M5 12l7-7 7 7 M12 5v15',fall:'M5 12l7 7 7-7 M12 19V4',
  search:'M18 10.5a7.5 7.5 0 1 1-15 0 7.5 7.5 0 1 1 15 0 M16 16l5 5'
};
export function registerComponents(app, statuses) {
  app.component('ico',{props:['name'],setup:()=>({icons}),template:'<svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path :d="icons[name]"/></svg>'});
  app.component('brand',{template:`<div class="brand">
    <svg viewBox="0 0 40 40" aria-hidden="true">
      <path d="M2 16 37 3 13 22 2 18Q0 17 2 16Z" fill="#66a6ff"/>
      <path d="M13 22 37 3 18 25 13 35Z" fill="#173cbe"/>
      <path d="M13 35 18 25 25 29Z" fill="#83baff"/>
      <path d="m18 25 19-22-7 33q-.4 2-2 .6Z" fill="#3465fa"/>
    </svg><span>Notify<span>Hub</span></span></div>`});
  app.component('status-pill',{props:['code'],setup:()=>({statuses}),template:'<span class="tag" :style="{color:statuses[code].color}"><i class="dot"></i>{{statuses[code].name}}</span>'});
}
