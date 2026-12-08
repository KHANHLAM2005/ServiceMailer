/* Offline diagram-only renderer. Never uses the user's browser profile. */
const fs=require('node:fs/promises');
const path=require('node:path');
const {pathToFileURL}=require('node:url');
const mods='/Users/khanhlam/.cache/codex-runtimes/codex-primary-runtime/dependencies/node/node_modules/';
const {chromium}=require(mods+'playwright');
const sharp=require(mods+'sharp');
async function main(){
 const root=path.resolve(process.argv[2]||path.join(__dirname,'..'));
 const manifest=JSON.parse(await fs.readFile(path.join(root,'manifest.json'),'utf8'));
 const selected=process.argv[3]?.split(',');
 await fs.mkdir(path.join(root,'qa','pdf-pages'),{recursive:true});
 const browser=await chromium.launch({executablePath:'/Applications/Google Chrome.app/Contents/MacOS/Google Chrome',headless:true});
 const results=[];
 try{
  for(const d of manifest.diagrams){
   if(selected&&!selected.includes(d.id))continue;
   const context=await browser.newContext({viewport:{width:d.width+80,height:d.height+80},deviceScaleFactor:(d.print_width_mm/25.4*300)/d.width});
   await context.route(/^https?:/,route=>route.abort());
   const page=await context.newPage();
   await page.goto(pathToFileURL(path.join(root,'html',d.id+'.html')).href,{waitUntil:'load'});
   await page.evaluate(()=>document.fonts.ready);
   const checks=await page.evaluate(()=>{
    const svg=document.querySelector('svg'),vb=svg.viewBox.baseVal;
    const ts=[...svg.querySelectorAll('text')].map(t=>{const b=t.getBBox();return {text:t.textContent,x:b.x,y:b.y,w:b.width,h:b.height,node:t.closest('[data-node-id]')?.getAttribute('data-node-id')||null}});
    const nodes=[...svg.querySelectorAll('[data-node-id]')].map(g=>{const sh=[...g.children].find(e=>['rect','polygon','ellipse','circle'].includes(e.tagName));const b=sh.getBBox();return {id:g.getAttribute('data-node-id'),x:b.x,y:b.y,w:b.width,h:b.height}});
    const area=(a,b)=>Math.max(0,Math.min(a.x+a.w,b.x+b.w)-Math.max(a.x,b.x))*Math.max(0,Math.min(a.y+a.h,b.y+b.h)-Math.max(a.y,b.y));
    const overlaps=[];
    for(let i=0;i<ts.length;i++)for(let j=i+1;j<ts.length;j++)if(area(ts[i],ts[j])>5)overlaps.push([ts[i].text,ts[j].text]);
    const intoNodes=[];
    for(const t of ts)for(const n of nodes)if(t.node!==n.id&&area(t,n)>5)intoNodes.push([t.text,n.id]);
    return {text_count:ts.length,overflow:ts.filter(t=>t.x<-.5||t.y<-.5||t.x+t.w>vb.width+.5||t.y+t.h>vb.height+.5),overlapping_text:overlaps,text_over_unrelated_node:intoNodes,font_families:[...new Set([...svg.querySelectorAll('text')].map(t=>getComputedStyle(t).fontFamily))]};
   });
   const svg=page.locator('svg');
   await svg.evaluate((el,d)=>{el.style.width=d.width+'px';el.style.minWidth=d.width+'px';el.style.height=d.height+'px'},d);
   const bytes=await svg.screenshot({omitBackground:false});
   await sharp(bytes).withMetadata({density:300}).png().toFile(path.join(root,'png',d.id+'.png'));
   await sharp(bytes).resize({width:Math.min(d.width,1200)}).png().toFile(path.join(root,'qa',d.id+'.png'));
   await svg.evaluate(el=>{el.style.removeProperty('width');el.style.removeProperty('min-width');el.style.removeProperty('height')});
   await page.pdf({path:path.join(root,'qa','pdf-pages',d.id+'.pdf'),preferCSSPageSize:true,printBackground:true});
   results.push({id:d.id,...checks});console.log(d.id,checks.overflow.length,checks.overlapping_text.length,checks.text_over_unrelated_node.length);
   await context.close();
  }
 }finally{await browser.close()}
 let merged=results;
 if(selected){const old=JSON.parse(await fs.readFile(path.join(root,'qa','render-checks.json'),'utf8'));merged=manifest.diagrams.map(d=>results.find(r=>r.id===d.id)||old.find(r=>r.id===d.id))}
 await fs.writeFile(path.join(root,'qa','render-checks.json'),JSON.stringify(merged,null,2));
}
main().catch(e=>{console.error(e);process.exit(1)});
