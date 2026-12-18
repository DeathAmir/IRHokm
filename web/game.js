const root=document.querySelector('main'), msg=document.querySelector('aside')
const suits='♠♥♦♣',ranks='2 3 4 5 6 7 8 9 10 J Q K A'.split(' ')
const chips=[1000,5000,10000,50000,100000,500000,1000000,-1]
const label=n=>n===-1?'∞':n===1e6?'1M':n/1000+'K'
let g={},avatar=+localStorage.avatar||1,chip=+localStorage.chip||1000,timer,busy=false,notice
const key=localStorage.sessionId || (localStorage.sessionId = Array.from(crypto.getRandomValues(new Uint8Array(16)),b=>b.toString(16).padStart(2,'0')).join(''))
const esc=x=>String(x).replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/"/g,'&quot;')
const nameOf=()=>localStorage.nick||'بازیکن'
const pic=n=>'<img src="'+n+'.jpg">'
const btn=(t,a,k='')=>'<button class="'+k+'" onclick="'+a+'">'+t+'</button>'
const pts=n=>+n===-1?'∞':(+n||0).toLocaleString('fa')
function home(){
 clearTimeout(timer);g={}
 root.innerHTML=`<header>تمرین • ${pts(localStorage.practice)} <span>آنلاین • ${pts(localStorage.online)}</span></header>
 <img class="logo" src="0.jpg"><h1>حکم ایرانی</h1>
 <input aria-label="نام" maxlength="14" placeholder="نام شما" value="${esc(localStorage.nick||'')}" oninput="localStorage.nick=this.value">
 <section>${[1,2,3,4,5].map(i=>btn(pic(i),'avatar='+i+';localStorage.avatar=avatar;home()',i===avatar?'chosen face':'face')).join('')}</section>
 <small>جایزهٔ برد • ${chip===-1?'با ورود به میز، امتیازت برای همیشه بی‌نهایت می‌شود':label(chip)+' امتیاز'}</small>
 <section dir="ltr">${chips.map((n,i)=>btn(label(n),'chip='+n+';localStorage.chip=chip;home()','coin c'+i+(chip===n?' chosen':''))).join('')}</section>
 ${btn('بازی آنلاین','api(1)','gold wide')}
 <div>${btn('میز خصوصی','api(2)')}${btn('ورود با کد','join()')}</div>
 ${btn('تمرین با ربات','practice()')}${btn('آموزش با استاد','teach(0)')}
 <footer>${btn('بازیابی میز','api(0)')} ${location.protocol==='file:'?btn('تنظیم سرور','server()'):''}</footer>`
}
function server(){
 const url=prompt('نشانی امن سرور',localStorage.url||'https://irautox.ir:4676')
 if(url && /^https:\/\/[a-z0-9.-]+(:\d+)?$/i.test(url))localStorage.url=url
}
function join(){const code=prompt('برای میز بی‌نهایت، ابتدا چیپ سیاه را انتخاب کن. کد میز را وارد کن');if(code)api(3,code.trim())}
function teach(i){
 const steps=['من استاد بهرامم. تو و نفر روبه‌رو هم‌تیمی هستید. با هم ۷ دست از ۱۳ دست بگیرید تا یک دور ببرید.','حاکم از روی پنج کارت اول حکم را تعیین می‌کند. اگر سه دل داری، دل انتخاب خوبی است. بعد هر نفر ۱۳ کارت دارد.','اولین کارت، خال زمینه است. اگر آن خال را داری باید همان را بازی کنی. آس بالاترین کارت و ۲ پایین‌ترین است.','اگر خال زمینه را نداری، می‌توانی با حکم ببُری یا کارت دیگری رد کنی. بالاترین حکم برنده است و برنده دست بعد را شروع می‌کند.','با برد عادی یک امتیاز می‌گیرید. برد ۷ بر صفر برای تیم حاکم ۲ و برای حریف ۳ امتیاز دارد. اولین تیم با ۷ امتیاز برندهٔ مسابقه است.','حکم پیک است. حریف آس دل انداخته و تو دل نداری. کدام کارت دست را می‌برد؟']
 root.innerHTML=`<article>${pic(1)}<h2>استاد بهرام • ${i+1} از ۶</h2><p>${steps[i]}</p>${i===5?btn('۲ ♠','practice()','gold')+btn('آس ♦','wrong()'):btn('ادامه','teach('+(i+1)+')','gold')}${btn('بازگشت','home()')}</article>`
}
function wrong(){tell('پیک حکم است. حتی ۲ پیک هم آس دل را می‌بُرد.')}
function tell(x){msg.textContent=x;clearTimeout(notice);notice=setTimeout(()=>msg.textContent='',4000)}
async function api(index,value){
 if(busy)return
 busy=true;clearTimeout(timer)
 const ctrl=new AbortController(),timeout=setTimeout(()=>ctrl.abort(),8000)
 if(index>0&&index<4)root.innerHTML='<article>'+pic(8)+'<h2>در حال اتصال…</h2></article>'
 try{
  const base=location.protocol==='file:'?(localStorage.url||'https://irautox.ir:4676'):''
  const res=await fetch(base+'/api',{method:'POST',headers:{'Content-Type':'application/json'},signal:ctrl.signal,body:JSON.stringify({key,name:nameOf(),avatar,chip,action:['state','quick','private','join','bots','play','leave'][index],code:value,card:value,step:g.step||0})})
  if(!res.ok)throw Error(res.status)
  const data=await res.json()
  localStorage.online=data.points
  if(!data.room){home();if(!index)tell('میز فعالی نداری');return}
  if(JSON.stringify(data)!==JSON.stringify(g)){g=data;draw()}
  if(g.win===undefined)timer=setTimeout(()=>api(0),650)
 }catch(e){home();tell(e.message==='400'?'کد یا حرکت معتبر نیست':'ارتباط برقرار نشد. برای اتصال دوباره «بازیابی میز» را بزن.')}
 finally{busy=false;clearTimeout(timeout)}
}
function leave(){if(g.local)home();else api(6)}
function play(c){if(!busy&&g.allowed.includes(c)){if(g.local){move(g,c);advance()}else api(5,c)}}
function card(c,hand=false){
 const s=suit(c),r=ranks[c%13]
 return `<button class="card ${s===1||s===2?'red':''}" ${hand?(g.allowed.includes(c)&&g.trump!==null?'onclick="play('+c+')"':'disabled'):''}><b>${r}<br>${suits[s]}</b>${c%13>=9?pic([3,2,1,8][c%13-9]):'<strong>'+suits[s]+'</strong>'}</button>`
}
function draw(){
 const {players:p,me:m,turn:t,trump:h,win:w}=g
 const exit=btn('خروج','leave()')
 if(!g.hand){
 root.innerHTML=`<article>${pic(7)}<h2>در انتظار بازیکن‌ها…</h2><p>کد میز <b dir="ltr">${esc(g.room)}</b> • ${label(g.chip)}</p>${p.filter(Boolean).map(x=>pic(x[1])+esc(x[0])).join(' ')}<p>${g.host?btn('تکمیل با ربات','api(4)','gold'):''}${exit}</p></article>`;return}
 const a=m%2,b=1-a
 const seat=i=>(m+i)%4
 const player=i=>`<div class="player pos${i} ${seat(i)===t?'active':''}">${pic(p[seat(i)][1])}<div>${seat(i)===g.king?'♛ ':''}${esc(p[seat(i)][0])}</div></div>`
 root.innerHTML=`<header>${exit}<div>ما ${g.score[a]} • آن‌ها ${g.score[b]}<br>دست‌ها ${g.tricks[a]} – ${g.tricks[b]}</div><span>حکم ${suits[h]||'؟'}<br>${label(g.chip)}</span></header>
 <div class="table">${[0,1,2,3].map(player).join('')}<div class="pile">${!g.pile.length&&!g.last.length?pic(6):""}${(g.pile.length?g.pile:g.last).map(([i,c])=>'<div class="pos'+((i-m+4)%4)+'">'+card(c)+'</div>').join('')}</div></div>
 ${w!==undefined?'<h2>'+(w===a?'پیروز شدید!':'حریف برنده شد')+'</h2>'+exit:h===null&&t===m?'حکم را انتخاب کن '+[0,1,2,3].map(i=>btn(suits[i],'play('+i+')','suit')).join(''):h===null?'حاکم در حال انتخاب حکم است…':t===m?'نوبت توست': 'نوبت '+esc(p[t][0])}
 <section class="hand" dir="ltr">${g.hand.map(c=>card(c,true)).join('')}</section>`
}
home()
