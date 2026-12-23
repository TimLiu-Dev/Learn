const {chromium}=require('playwright');const fs=require('fs'),path=require('path');
// Usage: node tools/audit.js [name-filter ...]   (needs: npm i --prefix tools playwright, plus Chrome)
const R=path.resolve(__dirname,'..');const only=process.argv.slice(2);
(async()=>{
const b=await chromium.launch({channel:'chrome'});
const files=['master_plan.html',...fs.readdirSync(R+'/lessons').filter(f=>f.endsWith('.html')).sort().map(f=>'lessons/'+f),...fs.readdirSync(R+'/exams').map(f=>'exams/'+f),...fs.readdirSync(R+'/reference').map(f=>'reference/'+f)].filter(f=>!only.length||only.some(o=>f.includes(o)));
const ext={},out={};
const work=async f=>{
 const ctx=await b.newContext({viewport:{width:1280,height:900}});const p=await ctx.newPage();
 const errs=[];p.on('pageerror',e=>errs.push('PAGEERR '+e.message));p.on('console',m=>{if(m.type()=='error')errs.push('CONSOLE '+m.text())});p.on('dialog',d=>{errs.push('DIALOG '+d.message());d.dismiss()});
 await p.goto('file://'+R+'/'+f);
 const o=out[f]={};
 const links=await p.$$eval('a[href]',a=>a.map(x=>x.getAttribute('href')));
 o.badLinks=[];
 for(const l of links){ if(/^https?:/.test(l)){(ext[l]??=new Set).add(f);continue}
  const [q,h]=l.split('#');const t=q?path.resolve(R,path.dirname(f),q):R+'/'+f;
  if(!fs.existsSync(t)){o.badLinks.push(l);continue}
  if(h&&!fs.readFileSync(t,'utf8').includes(`id="${h}"`))o.badLinks.push(l)}
 if(/^(lessons|exams)\//.test(f)){
  o.labs=await p.evaluate(async()=>{const r={};for(const id of Object.keys(LABS)){const L=LABS[id];
   const run=async c=>{try{const s=new Function(`"use strict";\n${c}\nif(typeof ${L.fnName}!=='function')throw new Error('nodef');return ${L.fnName};`)();
    let tm;const h=new Promise((_,j)=>{tm=setTimeout(()=>j(new Error('HANG>8s')),8000)});const res=await Promise.race([L.tests(s),h]);clearTimeout(tm);return {pass:res.filter(x=>x.passed).length,of:res.length,err:res.filter(x=>!x.passed).map(x=>x.name+': '+x.error)}}catch(e){return {err:['THROW '+e.message]}}};
   const sol=[];for(let i=0;i<3;i++)sol.push(await run(L.solution));const st=await run(L.starter);
   r[id]={fn:L.fnName,hints:L.hints?.length,equiv:!!(L.javaEquivalent||L.kotlinEquivalent),sol:sol.map(s=>`${s.pass}/${s.of}`).join(' '),solErr:sol.flatMap(s=>s.err),starter:`${st.pass}/${st.of}`,stErr:(st.err||[]).slice(0,1),dom:['code-lab-','results-lab-','hints-lab-','answer-lab-','status-lab-'].filter(x=>!document.getElementById(x+id))}}return r});
  o.quiz=await p.evaluate(()=>({n:QUIZZES.length,pos:QUIZZES.map(q=>'ABCD'[q.correct]).join(''),issues:QUIZZES.flatMap((q,i)=>{const x=[];if(q.options.length!=4||q.why.length!=4)x.push(`q${i+1} counts`);q.why.forEach((w,j)=>{const L='ABCD'[j];const ok=j==q.correct?w.startsWith(`CORRECT (${L})`):w.startsWith(`WRONG (${L})`);if(!ok)x.push(`q${i+1}${L} label "${w.slice(0,30)}"`)});const wc=q.options.map(o=>o.split(/\s+/).length);const cl=q.options.map(o=>o.length);if(!q.options.every(o=>/[={(;]|^[A-Z]{4,} /.test(o))&&Math.max(...wc)-Math.min(...wc)>2)x.push(`q${i+1} words ${wc}`);const m=cl[q.correct],oth=cl.filter((_,j)=>j!=q.correct);if(m>Math.max(...oth)*1.12)x.push(`q${i+1} correct longest ${cl}`);return x})}));
  // buttons
  const btns=await p.$$('.sim-shell button, .sim-controls button');o.simBtns=btns.length;
  for(let k=0;k<3;k++)for(const x of btns){try{if(await x.isVisible()&&await x.isEnabled())await x.click({timeout:1500})}catch(e){errs.push('CLICK '+(await x.textContent())+' '+e.message.slice(0,80))}}
  await p.waitForTimeout(600);
  // full UI completion
  await p.evaluate(async()=>{for(const id of Object.keys(LABS)){document.getElementById('code-lab-'+id).value=LABS[id].solution;await runLab(+id);cycleHint(+id);toggleAnswer(+id)}QUIZZES.forEach((q,i)=>answerQuiz(i,q.correct))});
  o.done=await p.evaluate(()=>document.getElementById('pill-complete')?.textContent);
  o.store=await p.evaluate(()=>Object.keys(localStorage).join());
 }
 await p.setViewportSize({width:390,height:844});
 o.overflow=await p.evaluate(()=>document.documentElement.scrollWidth-innerWidth);
 o.dupIds=await p.evaluate(()=>{const c={};document.querySelectorAll('[id]').forEach(e=>c[e.id]=(c[e.id]||0)+1);return Object.keys(c).filter(k=>c[k]>1)});
 o.errs=[...new Set(errs)];await ctx.close();
 const bad=[];if(o.badLinks.length)bad.push('LINKS '+o.badLinks);if(o.overflow>0)bad.push('OVERFLOW '+o.overflow);if(o.dupIds.length)bad.push('DUP '+o.dupIds);if(o.errs.length)bad.push('ERR '+o.errs);if(o.labs){for(const[k,l]of Object.entries(o.labs)){if(l.solErr.length)bad.push('LAB'+k+' solution '+l.solErr);const[a,z]=l.starter.split('/');if(a===z)bad.push('LAB'+k+' starter passes');if(l.dom.length||l.hints!==3||!l.equiv)bad.push('LAB'+k+' dom/hints')}if(!/Complete/.test(o.done))bad.push('NOT COMPLETE');bad.push(...o.quiz.issues.map(x=>'QUIZ '+x))}
 console.log((bad.length?'!! ':'ok ')+f+' '+bad.join(' | '));
};
const fq=[...files];await Promise.all(Array.from({length:6},async()=>{while(fq.length)await work(fq.shift())}));
if(only.length)await Promise.all(Object.keys(ext).map(async u=>{const s=await fetch(u,{redirect:'follow',signal:AbortSignal.timeout(15000)}).then(r=>r.status,e=>e.name);if(s!==200)console.log('LINK '+s+' '+u)}));
await b.close();
})();
