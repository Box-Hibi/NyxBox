'use strict';
const icons={
 grip:'M5 8.5h14M5 15.5h14',
 minus:'M5 12h14',
 sync:'M4 10a8 8 0 0 1 14-3l2 3m0-6v6h-6M20 14a8 8 0 0 1-14 3l-2-3m0 6v-6h6',
 align:'M3 5h18M7 10h10M3 15h18M6 20h12',
 blur:'M5 5q7-7 14 0t0 14q-7 7-14 0T5 5M12 2v20M16 7h.1M16 12h.1M16 17h.1M19 10h.1M19 14h.1',
 custom:'M5 3h14a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2zM7 20h10M8 12l2.8-3 2.2 2 2-2.5 2.2 3.5',
 flow:'M4 3h16v10H4zM4 17h10M4 21h7',
 grid:'M3 3h7v7H3zM14 3h7v7h-7zM3 14h7v7H3zM14 14h7v7h-7z',
 skip:'M12 12l-8 6q-2 1-2-1V7q0-2 2-1l8 6V7q0-2 2-1l8 5q1.5 1 0 2l-8 5q-2 1-2-1z',
 rewind:'M12 12l8 6q2 1 2-1V7q0-2-2-1l-8 6V7q0-2-2-1l-8 5q-1.5 1 0 2l8 5q2 1 2-1z',
 spark:'M12 1Q12 12 23 12Q12 12 12 23Q12 12 1 12Q12 12 12 1',
 expand:'M4 10V4h6m4 16h6v-6M20 4l-7 7M4 20l6-6',
 home:'M3 10 12 3l9 7v9q0 2-2 2h-4v-7H9v7H5q-2 0-2-2z',
 search:'M17 17l4 4M18.5 10.8a7.7 7.7 0 1 1-15.4 0 7.7 7.7 0 1 1 15.4 0',
 library:'M4 4v16M9 4v16M14 5l4-1 3 15-4 1z',
 user:'M16 8a4 4 0 1 1-8 0 4 4 0 1 1 8 0M4 21a8 7 0 0 1 16 0',
 play:'M6 4Q6 2 8 3L21 11Q22 12 21 13L8 21Q6 22 6 20Z',
 pause:'M5 5Q5 3 7 3H8Q10 3 10 5V19Q10 21 8 21H7Q5 21 5 19ZM14 5Q14 3 16 3H17Q19 3 19 5V19Q19 21 17 21H16Q14 21 14 19Z',
 next:'M4 4 16 12 4 20zM18 4h2v16h-2z',prev:'M20 4 8 12l12 8zM4 4h2v16H4z',
 heart:'M12 21C9 18 2 14 2 8.5 2 3 9 1 12 6c3-5 10-3 10 2.5C22 14 15 18 12 21Z',
 more:'M5 12h.1M12 12h.1M19 12h.1',back:'m15 5-7 7 7 7',arrow:'m9 5 7 7-7 7',down:'m5 9 7 7 7-7',
 plus:'M12 4v16M4 12h16',close:'M5 5l14 14M19 5 5 19',check:'m4 12 5 5L20 6',
 shuffle:'M3 6h2c6 0 8 12 14 12h2m-3-3 3 3-3 3M3 18h2c2 0 3-1 5-3m4-6c2-3 3-3 7-3m-3-3 3 3-3 3',
 repeat:'M3 11V9a4 4 0 0 1 4-4h13l-3-3m3 3-3 3M21 13v2a4 4 0 0 1-4 4H4l3 3m-3-3 3-3',
 download:'M12 3v12m-5-5 5 5 5-5M4 16v4h16v-4',
 upload:'M12 16V3m-5 5 5-5 5 5M4 16v4h16v-4',
 list:'M3 5h18M3 11h18M3 17h9M18 15v6m-3-3h6',
 queue:'M3 5h18M3 11h18M3 17h9M16 15l5 3-5 3z',
 lyrics:'M6 4h12a3 3 0 0 1 3 3v8a3 3 0 0 1-3 3h-6l-6 4v-4a3 3 0 0 1-3-3V7a3 3 0 0 1 3-3M7 9h10M7 13h6',
 music:'M9 17V5l12-2v12M9 9l12-2M9 17a3 3 0 1 1-6 0 3 3 0 1 1 6 0M21 15a3 3 0 1 1-6 0 3 3 0 1 1 6 0',
 clock:'M21 12a9 9 0 1 1-18 0 9 9 0 1 1 18 0M12 7v5l3 2',
 bars:'M4 20v-7M10 20V4M16 20V9M22 20V6',
 disc:'M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0M15 12a3 3 0 1 1-6 0 3 3 0 1 1 6 0',
 share:'M9 12H4v9h16v-9h-5M12 15V2m-4 4 4-4 4 4',
 eq:'M4 9v6M8 4v16M12 7v10M16 2v20M20 9v6',
 tune:'M4 6h6m4 0h6M10 4h4v4h-4zM4 12h12m4 0h1M15 10h4v4h-4zM4 18h2m4 0h10M6 16h4v4H6z',
 star:'M12 2Q12 12 22 12Q12 12 12 22Q12 12 2 12Q12 12 12 2',
 link:'M9 15l6-6M10 7l2-2a5 5 0 0 1 7 7l-2 2M14 17l-2 2a5 5 0 0 1-7-7l2-2',
 edit:'M4 16 17 3l4 4-13 13-5 1zM14 6l4 4',video:'M6 4.5h12q3.5 0 3.5 3.5v8q0 3.5-3.5 3.5H6q-3.5 0-3.5-3.5V8q0-3.5 3.5-3.5zM10 9l5 3-5 3z',
 trash:'M4 6h16M6 6l1 15h10l1-15M9 6V3h6v3M10 10v7m4-7v7',
 headphones:'M3 17v-5a9 9 0 1 1 18 0v5M3 14h4v7H5q-2 0-2-2zM21 14h-4v7h2q2 0 2-2z',
 up:'m5 15 7-7 7 7',moon:'M21 14A9 9 0 0 1 10 3 9 9 0 1 0 21 14Z'
};
function icon(key,filled=false,size=23){
 const solid=filled||['play','pause','next','prev','star'].includes(key);
 return `<svg aria-hidden="true" width="${size}" height="${size}" viewBox="0 0 24 24" fill="${solid?'currentColor':'none'}" stroke="currentColor" stroke-width="${key==='more'?3.6:solid?1:1.8}" stroke-linejoin="round" stroke-linecap="round"><path d="${icons[key]||icons.music}"/></svg>`;
}
// Geometry adapted from the five cat vectors provided with NyxBox.
function mascot(mood='curious'){
 const sleep=mood==='sleep',love=mood==='love',outline=sleep||love;
 const heart='M0 8L-9-1Q-13-8-6-10Q-2-11 0-6Q2-11 6-10Q13-8 9-1Z';
 const eyes=sleep?'<path fill="none" stroke="currentColor" stroke-width="4.4" stroke-linecap="round" d="M-21 4Q-13 14-5 4M5 4Q13 14 21 4"/>':
 love?[-14,14].map(x=>`<g transform="translate(${x},6)"><path class="heartBeat" d="${heart}"/></g>`).join(''):
 '<g class="catBlink"><rect x="-18" y="-4" width="10" height="20" rx="5" transform="rotate(-14 -13 6)"/><rect x="8" y="-4" width="10" height="20" rx="5" transform="rotate(14 13 6)"/></g>';
 return `<svg viewBox="-65 -65 130 130" aria-hidden="true" class="cat ${mood}">
 ${mood==='curious'?'<g stroke="currentColor" stroke-width="2" fill="none"><circle class="waveRing" r="46"/><circle class="waveRing second" r="46"/></g>':''}
 ${outline?'':'<circle fill="currentColor" r="46"/>'}
 <g class="catFace" stroke-width="3.4" stroke-linejoin="round" fill="${outline?'none':'#14122B'}" stroke="${outline?'currentColor':'#14122B'}">
 ${outline?`<path d="M-31-8L${sleep?'-24-30':'-27-34'}L-11-20Q0-24 11-20L${sleep?'24-30':'27-34'}L31-8L33 8Q33 32 0 35Q-33 32-33 8Z"/>`:
 '<path d="M-31-8L-11-20Q0-24 11-20L31-8L33 8Q33 32 0 35Q-33 32-33 8Z"/><path class="catEar" d="M-27-34L-11-20L-31-8Z"/><path d="M27-34L11-20L31-8Z"/>'}
 </g><g fill="currentColor">${eyes}</g>
 ${sleep?'<g fill="none" stroke="currentColor" stroke-width="3" stroke-linejoin="round" stroke-linecap="round"><path class="dream" d="M32-34H42L32-22H42"/><path class="dream second" d="M44-51H51L44-43H51"/></g>':''}
 </svg>`;
}
const logo=mascot('brandCat');
