function deal(g){
 const d=Array.from({length:52},(_,i)=>i)
 for(let i=51;i;i--){
  const j=Math.floor(Math.random()*(i+1))
  ;[d[i],d[j]]=[d[j],d[i]]
 }
 Object.assign(g,{hands:[0,1,2,3].map(i=>d.slice(13*i,13*i+13)),trump:null,turn:g.king,tricks:[0,0],pile:[],last:[]})
}
const suit=c=>Math.floor(c/13)
function legal(g){
 if(g.trump===null)return [0,1,2,3]
 const h=g.hands[g.turn],follow=h.filter(c=>g.pile.length&&suit(c)===suit(g.pile[0][1]))
 return follow.length?follow:h
}
function move(g,c){
 if(g.trump===null){g.trump=c;return}
 g.last=[]
 const h=g.hands[g.turn]
 h.splice(h.indexOf(c),1)
 g.pile.push([g.turn,c])
 g.turn=(g.turn+1)%4
 if(g.pile.length<4)return
 const power=x=>x%13+(suit(x)===g.trump?30:suit(x)===suit(g.pile[0][1])?15:0)
 g.turn=g.pile.reduce((a,b)=>power(a[1])>power(b[1])?a:b)[0]
 g.last=g.pile;g.pile=[]
 const t=g.turn%2
 if(++g.tricks[t]===7){
  g.score[t]+=g.tricks[1-t]?1:g.king%2===t?2:3
  if(g.score[t]>=7)g.win=t
  else {if(g.king%2!==t)g.king=(g.king+1)%4;deal(g)}
 }
}
function practice(){
 if(chip===-1)localStorage.practice=-1
 clearTimeout(timer)
 g={local:true,king:0,me:0,players:[[nameOf(),avatar],['آرش',5],['آوا',2],['سام',3]],score:[0,0],chip}
 deal(g);advance()
}
function advance(){
 g.hand=(g.trump===null?g.king?[]:g.hands[0].slice(0,5):g.hands[0].slice()).sort((a,b)=>a-b)
 g.allowed=g.turn?[]:legal(g)
 if(g.win===0 && +localStorage.practice!==-1)localStorage.practice=chip===-1?-1:(+localStorage.practice||0)+chip
 draw()
 if(g.turn&&g.win===undefined)timer=setTimeout(()=>{
  const options=legal(g)
  move(g,options[Math.floor(Math.random()*options.length)])
  advance()
 },g.last.length?1450:850)
}
