import {writeFileSync} from 'node:fs'
import {execFileSync as exec} from 'node:child_process'
const path=(d,f,s='none',w=1)=>'<path d="'+d+'" fill="'+f+'" stroke="'+s+'" stroke-width="'+w+'"/>'
const circle=(x,y,r,f,s='none',w=1)=>'<circle cx="'+x+'" cy="'+y+'" r="'+r+'" fill="'+f+'" stroke="'+s+'" stroke-width="'+w+'"/>'
const group=(t,v)=>'<g transform="'+t+'">'+v+'</g>'
const gold='#ffc765',ink='#172339',cream='#fff5de',red='#cb3049',jade='#008d83'
const star=path('M0 -12 Q1 -1 9 0 Q1 1 0 12 Q-1 1 -9 0 Q-1 -1 0 -12',gold)
const mirror=v=>v+group('translate(256 0) scale(-1 1)',v)
const gems=Array.from({length:7},(_,i)=>circle(80+16*i,48,4,i%2?red:cream)).join('')
// Adapted from the supplied SVG Repo chip, in the original coordinate system.
const rim=['M248.083 .003c-15.721 0-31.094 1.479-46.003 4.274v61.302h92V4.276C279.173 1.481 263.802 .003 248.083 .003z','M202.08 429.579v62.301c14.909 2.796 30.283 4.275 46.003 4.275 15.718 0 31.089-1.479 45.997-4.274v-62.302H202.08z','M432.217 81.845l-52.496 31.903 47.78 78.62 52.681-32.016C469.141 131.157 452.761 104.587 432.217 81.845z','M68.66 302.79l-52.991 32.204c10.94 29.238 27.236 55.858 47.7 78.669l53.071-32.253z','M427.624 302.385l-47.602 78.728 53.142 32.131c20.41-22.855 36.651-49.507 47.526-78.774z','M63.572 82.264c-20.492 22.786-36.818 49.388-47.793 78.612l52.757 31.898 47.602-78.728z']
function chip(color){
 return group('translate(4 4) scale(.5)',circle(248,248,248,color)+circle(248,248,163.5,color,'white',13.5)+rim.map(d=>path(d,'#f0f2f2')).join(''))
}
function portrait(i){
 const lady=i===0||i===2||i===4
 const hair=['#291c36','#3b2330','#803235','#e7d6b7','#191d36'][i]
 const dress=[jade,red,'#6344a4','#24509d',red][i]
 const skin=i===1?'#cc7953':'#ffce99'
 const eye=path('M75 110 Q93 93 114 109 Q93 128 75 110',cream)+circle(96,109,8,ink)+circle(98,106,2.4,'white')+path('M66 100L78 106Q96 95 115 109Q93 100 79 114Z M73 94Q89 76 112 92L111 95Q90 86 73 94',hair)
 const crown=path('M67 60L56 15 96 35 128 4 160 35 200 15 189 60Z',gold,ink,3)+path('M69 51H187','none','#ac5728',14)+gems+path('M128 14l10 12-10 13-10-13z',jade)
 return path('M39 201C12 166 53 130 47 88Q46 20 128 19Q214 20 209 104C206 141 249 179 209 222Z',hair)+
 path('M12 256Q21 194 108 186L128 215 148 186Q235 194 244 256Z',dress,ink,4)+
 mirror(path('M33 251L60 209 110 256M80 194L128 251','none',gold,6))+
 path('M107 154V192L128 219 149 192V154Z','#de805c')+
 path('M63 85Q128 3 193 85L184 142Q173 175 128 188Q83 175 72 142Z',skin)+
 path('M55 116Q52 36 118 36Q207 32 200 126Q171 102 161 61Q94 88 55 82',hair)+
 mirror(eye+circle(80,132,6,'#ef997a')+circle(61,148,8,gold)+path('M61 154l8 13-8 13-8-13z',jade,gold,2))+
 path('M129 111L121 133L134 133','#df825d')+
 (lady?path('M105 148Q120 145 128 147Q136 143 151 147Q127 171 105 148',red)+path('M113 149Q128 151 144 148Q128 156 113 149',cream):
 path('M71 134Q128 188 185 134Q179 194 128 205Q77 194 71 134M128 145Q92 132 83 159Q116 168 128 145Q140 168 173 159Q164 132 128 145',hair))+
 (i===1?path('M50 72Q92 -40 193 52L207 76Z',red,ink,3)+circle(152,49,12,gold):crown)+circle(128,229,11,gold)+circle(128,229,7,red)
}
const gift=mirror(path('M128 98C-9 68 89 -30 128 98','none',gold,22))+path('M44 105H212V222H44Z','#bc2947')+path('M31 85H225V126H31Z','#f45556')+path('M110 85H146V222H110Z',gold)+group('translate(128 166) scale(2)',star)+group('translate(34 54)',star)+group('translate(217 30)',star)
const back=Array.from({length:16},(_,i)=>group('rotate('+i*22.5+' 128 128)',path('M128 12Q72 58 128 128Q184 58 128 12Z','none',gold,3))).join('')+circle(128,128,40,ink,gold,4)+group('translate(128 128) scale(2.5)',star)
const tiles=['#19847e','#376ccc','#cb3657','#854eae','#c45c31','#238453','#edc92f','#111322'].map(chip).concat([0,1,2,3,4].map(portrait),gift,back)
function save(name,w,h,v){
 const svg='<svg xmlns="http://www.w3.org/2000/svg" width="'+w+'" height="'+h+'">'+v+'</svg>'
 const tmp='/tmp/irhokm-'+name
 writeFileSync(tmp+'.svg',svg)
 exec('inkscape',[tmp+'.svg','-o',tmp+'.png'])
 exec('convert',[tmp+'.png','-quality','94','android/assets/'+name+'.webp'])
}
save('art',1024,1024,tiles.map((v,i)=>group('translate('+i%4*256+' '+Math.floor(i/4)*256+')',v)).join(''))
const emblem=path('M128 8C110 66 8 101 21 164Q42 225 112 183L88 242H168L144 183Q214 225 235 164C248 101 146 66 128 8',gold)+path('M74 113L104 131 128 91 152 131 182 113 166 166H90Z',ink)
save('logo',256,256,emblem)
exec('convert',['-size','256x256','xc:'+ink,'/tmp/irhokm-logo.png','-composite','android/res/drawable/icon.png'])
const pattern=Array.from({length:18},(_,i)=>group('translate('+((i%3)*256-128)+' '+(Math.floor(i/3)*256-128)+')',back)).join('')
save('felt',512,1024,'<defs><radialGradient id="f"><stop stop-color="#106c60"/><stop offset="1" stop-color="#073233"/></radialGradient></defs><rect width="512" height="1024" fill="url(#f)"/><g opacity=".055">'+pattern+'</g><rect x="17" y="17" width="478" height="990" rx="230" fill="none" stroke="#ad934c" stroke-width="3"/><rect x="26" y="26" width="460" height="972" rx="225" fill="none" stroke="#ad934c"/>')
const shapes=['M0 -12C-4 -6 -11 -4 -11 2Q-10 10 -2 6L-5 11H5L2 6Q10 10 11 2C11 -4 4 -6 0 -12','M0 11C-22 -6 -6 -17 0 -7C6 -17 22 -6 0 11','M0 -12L9 0 0 12 -9 0Z','M-3 -1C-14 -16 14 -16 3 -1C16 -8 13 14 2 5L5 11H-5L-2 5C-13 14 -16 -8 -3 -1']
function card(i){
 const n=i%13+2,s=Math.floor(i/13),color=s===1||s===2?red:ink
 const pip=(x,y,k=1)=>group('translate('+x+' '+y+') scale('+k+' '+(y>112?-k:k)+')',path(shapes[s],color))
 const twin=v=>v+group('translate(160 224) rotate(180)',v)
 const index='<text x="18" y="32" font-family="DejaVu Serif" font-size="'+(n===10?22:30)+'" font-weight="bold" text-anchor="middle" fill="'+color+'">'+(n<11?n:'JQKA'[n-11])+'</text>'+pip(18,49)
 let v=''
 if(n===14)v=pip(80,112,3.8)
 else if(n>=11){
 const person=portrait([1,4,3][n-11]).replaceAll(jade,['#125591','#ad212d','#cc2941','#124381'][s])
 v=twin(path('M33 15H127V113H33Z','#fff2c8',ink,2)+group('translate(33 17) scale(.37)',person)+path('M34 110L123 87V110Z',color,ink,2)+path('M35 105L123 82','none',gold,4)+pip(45,28,.8)+(n===12?circle(117,73,9,red,gold,3):path('M111 97L114 42 122 26 124 44 117 97Z',gold,ink,2)))
 }else{
 const ys=n<4?[40,184]:n<6?[40,184]:n<9?[40,112,184]:[40,88,136,184]
 for(const y of ys)for(const x of (n<4?[80]:[50,110]))v+=pip(x,y,1.26)
 if([3,5,9].includes(n))v+=pip(80,112,1.26)
 if(n===7||n===8||n===10)v+=twinPips(n)
 function twinPips(n){const y=n===10?64:76;return pip(80,y,1.2)+(n===7?'':pip(80,224-y,1.2))}
 }
 return '<rect width="160" height="224" rx="10" fill="#fffcf2"/>'+twin(index)+v
}
save('deck',2080,896,Array.from({length:52},(_,i)=>group('translate('+i%13*160+' '+Math.floor(i/13)*224+')',card(i))).join(''))
