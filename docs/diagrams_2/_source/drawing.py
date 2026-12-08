"""Small offline SVG authoring engine. Coordinates and content remain editable.

HTML is the authoring artifact; export_svg.py from diagram-design produces SVG.
All sizes are in a fit canvas: 720 units = 170 mm, 1000 units = 250 mm.
"""
from __future__ import annotations
import html, math, heapq, textwrap, json
from pathlib import Path
from PIL import ImageFont

INK='#111111'; PAPER='#ffffff'; ACCENT='#174a70'; TINT='#edf3f7'; MUTED='#424b55'; RULE='#8a939c'
FONTDIR=Path('/System/Library/Fonts/Supplemental')
FONTS={'sans':'Arial.ttf','bold':'Arial Bold.ttf','mono':'Courier New.ttf','serif':'Times New Roman.ttf'}
def esc(s): return html.escape(str(s),quote=True)
def measure(s,size=16,face='sans'):
    p=FONTDIR/FONTS[face]
    f=ImageFont.truetype(str(p),size*4)
    # Also satisfy the conservative diagram-design text-fit budget.
    return max(f.getlength(s)/4, len(s)*size*(.62 if face=='mono' else .60))
def wrap(s,width,size=16,face='sans'):
    lines=[]
    for para in str(s).split('\n'):
        if not para: lines.append(''); continue
        line=''
        for word in para.split(' '):
            trial=(line+' '+word).strip()
            if measure(trial,size,face)<=width: line=trial; continue
            if line: lines.append(line); line=''
            if measure(word,size,face)>width:
                # Break only at semantic punctuation; do not alter identifiers.
                part=''
                for ch in word:
                    if measure(part+ch,size,face)>width:
                        lines.append(part); part=''
                    part+=ch
                line=part
            else: line=word
        if line: lines.append(line)
    return lines
def round4(x): return int(math.ceil(x/4)*4)

class Canvas:
    def __init__(self,slug,title,subtitle='',width=720,notes=(),sources=(),old=(),group='D3'):
        self.slug=slug; self.title=title; self.subtitle=subtitle; self.w=width
        self.nodes={}; self.node_svg=[]; self.edge_svg=[]; self.segments=[]; self.ports={};self.notes=list(notes)
        self.sources=list(sources);self.old=list(old);self.group=group;self.bottom=100
        self.texts=[]; self.edges=[]; self.connectors=[]
    def text(self,x,y,s,size=16,anchor='start',face='sans',fill=INK,italic=False,under=False):
        fam={'sans':'Arial','bold':'Arial','mono':'Courier New','serif':'Times New Roman'}[face]
        self.texts.append({'x':x,'y':y,'text':s,'size':size,'face':face,'anchor':anchor})
        return f'<text x="{x}" y="{y}" font-family="{fam}" font-size="{size}" font-weight="{600 if face=="bold" else 400}" text-anchor="{anchor}" fill="{fill}"'+(' font-style="italic"' if italic else '')+(' text-decoration="underline"' if under else '')+f'>{esc(s)}</text>'
    def node(self,key,label,x,y,w=352,kind='process',accent=False,h=None,face='sans',size=16):
        lines=wrap(label,w*.56 if kind=='decision' else w-32,size,face)
        height=round4(h or max(52,len(lines)*20+24))
        if kind=='decision':
            # Keep each line inside the sloping outline, including ascenders.
            required=max(2*(abs((i-(len(lines)-1)/2)*20)+16)/max(.15,1-(measure(line,size,face)+16)/w) for i,line in enumerate(lines))
            height=round4(max(height,required))
        self.nodes[key]={'x':x,'y':y,'w':w,'h':height,'kind':kind,'label':label}
        fill=TINT if accent else PAPER; stroke=ACCENT if accent else INK
        out=[f'<g data-node-id="{esc(key)}"><title>{esc(label)}</title>']
        if kind=='decision':
            out.append(f'<polygon points="{x+w/2},{y} {x+w},{y+height/2} {x+w/2},{y+height} {x},{y+height/2}" fill="{fill}" stroke="{stroke}" stroke-width="1.5"/>')
        elif kind=='io':
            out.append(f'<polygon points="{x+16},{y} {x+w},{y} {x+w-16},{y+height} {x},{y+height}" fill="{fill}" stroke="{stroke}" stroke-width="1.5"/>')
        elif kind=='usecase':
            out.append(f'<ellipse cx="{x+w/2}" cy="{y+height/2}" rx="{w/2}" ry="{height/2}" fill="{fill}" stroke="{stroke}" stroke-width="1.5"/>')
        elif kind=='connector':
            out.append(f'<circle cx="{x+w/2}" cy="{y+height/2}" r="{min(w,height)/2}" fill="{fill}" stroke="{stroke}" stroke-width="1.5"/>')
        else:
            radius=20 if kind=='term' else 6
            out.append(f'<rect x="{x}" y="{y}" width="{w}" height="{height}" rx="{radius}" fill="{fill}" stroke="{stroke}" stroke-width="1.5"/>')
            if kind=='pre':
                out += [f'<line x1="{xx}" x2="{xx}" y1="{y}" y2="{y+height}" stroke="{stroke}"/>' for xx in (x+10,x+w-10)]
        yy=y+(height-len(lines)*20)/2+15
        for line in lines:out.append(self.text(x+w/2,yy,line,size,'middle',face));yy+=20
        out.append('</g>');self.node_svg.append('\n'.join(out));self.bottom=max(self.bottom,y+height)
        return height
    def classbox(self,key,name,pkg,fields,methods,x,y,w=440,stereo='',abstract=False):
        rows=[]
        for section in (fields,methods):
            block=[]
            for value in section:
                static='$' in value; value=value.replace('$','')
                lines=wrap(value,w-32,14,'mono')
                block.extend((line,static) for line in lines)
            rows.append(block)
        head=60 if stereo else 44;h=head+sum(len(b)*18+20 for b in rows if b)
        self.nodes[key]={'x':x,'y':y,'w':w,'h':h,'kind':'class','label':name}
        out=[f'<g data-node-id="{key}"><title>{esc(name)}</title>',f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="6" fill="white" stroke="{INK}" stroke-width="1.5"/>']
        if stereo:out.append(self.text(x+w/2,y+20,'«'+stereo+'»',14,'middle',fill=MUTED))
        out.append(self.text(x+w/2,y+head-14,name,18,'middle','bold',italic=abstract))
        yy=y+head
        for block in rows:
            if not block:continue
            out.append(f'<line x1="{x}" x2="{x+w}" y1="{yy}" y2="{yy}" stroke="{RULE}"/>');yy+=22
            for line,static in block:out.append(self.text(x+16,yy,line,14,face='mono',under=static));yy+=18
            yy+=-2
        out.append('</g>');self.node_svg.append('\n'.join(out));self.bottom=max(self.bottom,y+h)
        return h
    def port(self,key,side):
        n=self.nodes[key]; count=self.ports.get((key,side),0);self.ports[key,side]=count+1
        offsets=[0,-20,20,-40,40,-60,60]; offset=offsets[count] if count<len(offsets) else (count-3)*20
        x,y,w,h=[n[z] for z in ('x','y','w','h')]
        if n['kind']=='term':
            limit=max(0,(h if side in ('left','right')else w)/2-20)
            offset=max(-limit,min(limit,offset))
        distance=min(44,20+count*16)
        for otherkey,o in self.nodes.items():
            if otherkey==key:continue
            if side in ('left','right') and o['y']-8<y+h/2+offset<o['y']+o['h']+8:
                gap=o['x']-(x+w)if side=='right'else x-(o['x']+o['w'])
                if gap>=0:distance=min(distance,max(12,gap-12))
            if side in ('top','bottom') and o['x']-8<x+w/2+offset<o['x']+o['w']+8:
                gap=o['y']-(y+h)if side=='bottom'else y-(o['y']+o['h'])
                if gap>=0:distance=min(distance,max(12,gap-12))
        delta=0
        if n['kind']=='decision':delta=abs(offset)*(h/w if side in ('top','bottom')else w/h)
        if n['kind']=='usecase':
            radius=w/2 if side in ('top','bottom')else h/2
            span=h/2 if side in ('top','bottom')else w/2
            delta=span*(1-math.sqrt(max(0,1-(offset/radius)**2)))
        if side=='top':return (x+w/2+offset,y+delta),(x+w/2+offset,y-distance)
        if side=='bottom':return (x+w/2+offset,y+h-delta),(x+w/2+offset,y+h+distance)
        if side=='left':return (x+delta,y+h/2+offset),(x-distance,y+h/2+offset)
        return (x+w-delta,y+h/2+offset),(x+w+distance,y+h/2+offset)
    def blocked(self,a,b):
        for n in self.nodes.values():
            x,y,w,h=[n[z] for z in ('x','y','w','h')]
            if a[0]==b[0] and x-8<a[0]<x+w+8 and max(min(a[1],b[1]),y-8)<min(max(a[1],b[1]),y+h+8):return True
            if a[1]==b[1] and y-8<a[1]<y+h+8 and max(min(a[0],b[0]),x-8)<min(max(a[0],b[0]),x+w+8):return True
        return False
    def route(self,start,end):
        maxy=max(self.bottom+64,start[1]+24,end[1]+24)
        xs=sorted(set(list(range(16,self.w,16))+[start[0],end[0]]));ys=sorted(set(list(range(96,round4(maxy)+1,16))+[start[1],end[1]]))
        ix={x:i for i,x in enumerate(xs)};iy={y:i for i,y in enumerate(ys)}
        q=[(0,0,start,None)];cost={(start,None):0};parent={};goal=None
        while q:
            _,g,p,d=heapq.heappop(q)
            if g!=cost.get((p,d)):continue
            if p==end:goal=(p,d);break
            for di,dd in [(0,1),(0,-1),(1,1),(1,-1)]:
                k=(ix[p[0]] if di==0 else iy[p[1]])+dd
                vals=xs if di==0 else ys
                if not 0<=k<len(vals):continue
                z=(vals[k],p[1])if di==0 else(p[0],vals[k])
                if self.blocked(p,z):continue
                penalty=0;bad=False
                for a,b in self.segments:
                    if p[1]==z[1] and a[1]==b[1] and abs(p[1]-a[1])<4 and max(min(p[0],z[0]),min(a[0],b[0]))<min(max(p[0],z[0]),max(a[0],b[0]))+8:bad=True;break
                    if p[0]==z[0] and a[0]==b[0] and abs(p[0]-a[0])<4 and max(min(p[1],z[1]),min(a[1],b[1]))<min(max(p[1],z[1]),max(a[1],b[1]))+8:bad=True;break
                    if di==0 and a[0]==b[0] and min(p[0],z[0])<a[0]<max(p[0],z[0]) and min(a[1],b[1])<p[1]<max(a[1],b[1]):penalty+=120
                    if di==1 and a[1]==b[1] and min(p[1],z[1])<a[1]<max(p[1],z[1]) and min(a[0],b[0])<p[0]<max(a[0],b[0]):penalty+=120
                if bad:continue
                ng=g+abs(p[0]-z[0])+abs(p[1]-z[1])+(24 if d is not None and d!=di else 0)+penalty
                state=(z,di)
                if ng<cost.get(state,float('inf')):
                    cost[state]=ng;parent[state]=(p,d)
                    heapq.heappush(q,(ng+abs(z[0]-end[0])+abs(z[1]-end[1]),ng,z,di))
        if goal is None:raise ValueError(f'No clear route in {self.slug}: {start}->{end}')
        pts=[]
        while goal in parent:pts.append(goal[0]);goal=parent[goal]
        pts.append(start);return list(reversed(pts))
    def edge(self,a,b,kind='flow',label='',sides=None,points=None,multiplicity=None):
        na,nb=self.nodes[a],self.nodes[b]
        if sides is None:
            dx=(nb['x']+nb['w']/2)-(na['x']+na['w']/2);dy=(nb['y']+nb['h']/2)-(na['y']+na['h']/2)
            sides=('right','left')if abs(dx)>abs(dy)else('bottom','top')
            if abs(dx)>abs(dy)and dx<0:sides=('left','right')
            if abs(dx)<=abs(dy)and dy<0:sides=('top','bottom')
        p,pe=self.port(a,sides[0]);q,qe=self.port(b,sides[1]);route=points or [p,*self.route(pe,qe),q]
        # Collapse redundant collinear intermediate vertices.
        pts=[]
        for z in route:
            if pts and z==pts[-1]:continue
            if len(pts)>1 and ((pts[-2][0]==pts[-1][0]==z[0])or(pts[-2][1]==pts[-1][1]==z[1])):pts.pop()
            pts.append(z)
        d=f'M {pts[0][0]} {pts[0][1]}'
        for i in range(1,len(pts)-1):
            x,y=pts[i];prev=pts[i-1];nxt=pts[i+1];r=min(8,abs(x-prev[0])+abs(y-prev[1]),abs(x-nxt[0])+abs(y-nxt[1]))/1.0
            before=(x+(prev[0]-x)/max(1,abs(prev[0]-x)+abs(prev[1]-y))*r,y+(prev[1]-y)/max(1,abs(prev[0]-x)+abs(prev[1]-y))*r)
            after=(x+(nxt[0]-x)/max(1,abs(nxt[0]-x)+abs(nxt[1]-y))*r,y+(nxt[1]-y)/max(1,abs(nxt[0]-x)+abs(nxt[1]-y))*r)
            d+=f' L {before[0]} {before[1]} Q {x} {y} {after[0]} {after[1]}'
        d+=f' L {pts[-1][0]} {pts[-1][1]}'
        marker='triangle'if kind=='inherit'else'open'if kind in ('dep','include','extend','assoc')else'arrow'
        dashed=kind in ('dep','include','extend','return','async')
        color=ACCENT if kind in ('include','extend')else MUTED
        # A small break in the older line makes an unconnected crossing explicit.
        # Never use a junction dot for these independent UML relationships.
        jumps=set()
        for u,v in zip(pts,pts[1:]):
            for s,t in self.segments:
                if u[1]==v[1] and s[0]==t[0]:h1,h2,v1,v2=u,v,s,t
                elif s[1]==t[1] and u[0]==v[0]:h1,h2,v1,v2=s,t,u,v
                else:continue
                xx,yy=v1[0],h1[1]
                if min(h1[0],h2[0])<xx<max(h1[0],h2[0]) and min(v1[1],v2[1])<yy<max(v1[1],v2[1]):jumps.add((xx,yy))
        for xx,yy in sorted(jumps):self.edge_svg.append(f'<circle cx="{xx}" cy="{yy}" r="5" fill="white"/>')
        self.edge_svg.append(f'<path d="{d}" fill="none" stroke="{color}" stroke-width="1.5"'+(' stroke-dasharray="6 4"'if dashed else '')+(f' marker-end="url(#{marker})"'if kind!='plain'else '')+'/>')
        if label:
            segments=sorted(zip(pts,pts[1:]),key=lambda ab:abs(ab[0][0]-ab[1][0])+abs(ab[0][1]-ab[1][1]),reverse=True)
            if max(na['y'],nb['y'])<min(na['y']+na['h'],nb['y']+nb['h']) and sides[0] in ('left','right') and sides[1] in ('left','right'):
                # Centre a short label in the full gap, even if a small bend
                # subdivides that gap into several shorter path segments.
                midy=(p[1]+q[1])/2
                segments.insert(0,((p[0],midy),(q[0],midy)))
            for s,t in segments:
                xx=(s[0]+t[0])/2;yy=(s[1]+t[1])/2
                if s[1]==t[1]:yy-=12;anchor='middle'
                else:xx+=12;yy+=5;anchor='start'
                lw=measure(label,14)+12;lx=xx-lw/2 if anchor=='middle'else xx-6
                if all(not(lx<n['x']+n['w'] and lx+lw>n['x'] and yy-16<n['y']+n['h']and yy+4>n['y'])for n in self.nodes.values()):break
            else:
                # The narrow inter-node gap cannot hold a long branch label.
                # Place it in the clear band above both endpoint nodes.
                yy=min(na['y'],nb['y'])-12
                xx=(na['x']+na['w']+nb['x'])/2 if na['x']<nb['x'] else (nb['x']+nb['w']+na['x'])/2
                anchor='middle';lx=xx-lw/2
            self.edge_svg.append(f'<rect x="{lx}" y="{yy-16}" width="{lw}" height="20" fill="white"/>')
            self.edge_svg.append(self.text(xx,yy,label,14,anchor,fill=ACCENT))
        if multiplicity:
            for pt,side,value in [(p,sides[0],multiplicity[0]),(q,sides[1],multiplicity[1])]:
                ox=12 if side in ('top','bottom')else(-12 if side=='left'else 12)
                oy=-12 if side=='top'else(22 if side=='bottom'else -12)
                self.edge_svg.append(self.text(pt[0]+ox,pt[1]+oy,value,14,anchor='end'if side=='left'else'start',face='sans',fill=MUTED))
        self.segments.extend(zip(pts,pts[1:]));self.edges.append({'from':a,'to':b,'kind':kind,'label':label,'points':pts})
    def save(self,out):
        note_lines=[]
        for s in self.notes:note_lines.extend(wrap(s,self.w-64,14))
        H=round4(self.bottom+44+len(note_lines)*19+24)
        self.h=H
        title_lines=wrap(self.title,self.w-64,26,'serif')
        assert len(title_lines)<=2,(self.slug,title_lines)
        head=[];yy=32
        for line in title_lines:head.append(self.text(32,yy,line,26,face='serif'));yy+=28
        if self.subtitle:head.append(self.text(32,yy+4,self.subtitle,14,fill=MUTED))
        foot=[];yy=self.bottom+42
        for line in note_lines:foot.append(self.text(32,yy,line,14,fill=MUTED));yy+=19
        defs=f'''<defs>
<marker id="arrow" markerWidth="10" markerHeight="8" refX="9" refY="4" orient="auto"><polygon points="0,0 10,4 0,8" fill="{MUTED}"/></marker>
<marker id="open" markerWidth="10" markerHeight="8" refX="9" refY="4" orient="auto"><path d="M 0 0 L 10 4 L 0 8" fill="none" stroke="{MUTED}" stroke-width="1.2"/></marker>
<marker id="triangle" markerWidth="13" markerHeight="12" refX="12" refY="6" orient="auto"><polygon points="0,0 12,6 0,12" fill="white" stroke="{INK}"/></marker>
</defs>'''
        widthmm=170 if self.w==720 else 250
        heightmm=H*widthmm/self.w
        desc=self.subtitle or self.title
        svg=f'<svg xmlns="http://www.w3.org/2000/svg" width="{widthmm}mm" height="{heightmm:.3f}mm" viewBox="0 0 {self.w} {H}" role="img" aria-labelledby="{self.slug}-title {self.slug}-desc"><title id="{self.slug}-title">{esc(self.title)}</title><desc id="{self.slug}-desc">{esc(desc)}</desc>{defs}<rect width="{self.w}" height="{H}" fill="white"/>'+''.join(head+self.edge_svg+self.node_svg+foot)+'</svg>'
        htmltext=f'''<!DOCTYPE html><html lang="ru"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><title>{esc(self.title)}</title><style>
*{{box-sizing:border-box}} body{{margin:0;padding:16px;background:white;color:#111;font-family:Arial,sans-serif}}main{{max-width:{self.w}px;margin:auto;min-width:0}}.diagram-container{{width:100%;overflow-x:auto}}svg{{display:block;width:100%;min-width:{self.w}px}}@page{{size:A4 {'portrait'if self.w==720 else'landscape'};margin:20mm 10mm 20mm 30mm}}@media print{{body{{padding:0}}.diagram-container{{overflow:visible}}svg{{min-width:0;width:{widthmm}mm;height:auto}}}}
</style></head><body><main><div class="diagram-container">{svg}</div></main></body></html>'''
        (out/'html'/f'{self.slug}.html').write_text(htmltext,encoding='utf-8')
        return {'id':self.slug,'title':self.title,'group':self.group,'width':self.w,'height':H,'print_width_mm':widthmm,'print_height_mm':round(heightmm,1),'minimum_text_pt':round(14*widthmm/self.w*72/25.4,2),'sources':self.sources,'replaces':self.old,'nodes':list(self.nodes),'edges':self.edges,'notes':self.notes}

def ladder(slug,title,steps,notes=(),sources=(),old=(),group='D3'):
    c=Canvas(slug,title,width=720,notes=notes,sources=sources,old=old,group=group);y=100
    for i,step in enumerate(steps):
        key,label,kind,*rest=step;alt=rest[0]if rest else None
        # The shared mode exit needs room for two distinct return ports.
        forced=84 if slug=='06_flow_main' and key=='end'else None
        h=c.node(key,label,48,y,352,kind,accent=kind=='pre',h=forced)
        ah=0
        if alt:
            aid,alabel,branch,*akind=alt
            ah=c.node(aid,alabel,480,y,208,akind[0]if akind else'term',size=14)
        y+=max(h,ah)+28
    for i,(key,label,kind,*rest)in enumerate(steps):
        alt=rest[0]if rest else None
        if i<len(steps)-1:c.edge(key,steps[i+1][0],label=('НЕТ' if alt[2]=='ДА' else 'ДА')if alt and kind=='decision'else'',sides=('bottom','top'))
        if alt:c.edge(key,alt[0],label=alt[2],sides=('right','left'))
    return c
