// The cars, made from sums. Right-handed: x across, y up, z back (the front is -z), in metres.
import * as T from 'three';
export const MAT={body:0,glass:1,dark:2,rim:3,red:4,white:5,trim:6,accent:7,amber:8};
const lerp=(a,b,t)=>a+(b-a)*t;
function curve(keys,z){ // monotone smooth between keys [z,...v]
  const n=keys.length;if(z<=keys[0][0])return keys[0].slice(1);if(z>=keys[n-1][0])return keys[n-1].slice(1);
  let i=0;while(z>keys[i+1][0])i++;const a=keys[i],b=keys[i+1],h=b[0]-a[0],t=(z-a[0])/h,o=[];
  for(let k=1;k<a.length;k++){const d=(b[k]-a[k])/h,p=i>0?(a[k]-keys[i-1][k])/(a[0]-keys[i-1][0]):d,q=i<n-2?(keys[i+2][k]-b[k])/(keys[i+2][0]-b[0]):d;
    let m0=p*d<=0?0:2*p*d/(p+d),m1=q*d<=0?0:2*q*d/(q+d);if(i==0)m0=d;if(i==n-2)m1=d;
    const t2=t*t,t3=t2*t;o.push((2*t3-3*t2+1)*a[k]+(t3-2*t2+t)*h*m0+(-2*t3+3*t2)*b[k]+(t3-t2)*h*m1)}
  return o}
export class Car{constructor(){this.g={}}
  add(m,geo,x=0,y=0,z=0,rx=0,ry=0,rz=0){geo=geo.index?geo.toNonIndexed():geo;const M=new T.Matrix4().makeRotationFromEuler(new T.Euler(rx,ry,rz));M.setPosition(x,y,z);geo.applyMatrix4(M);(this.g[m]??=[]).push(geo);return this}
  both(m,f,x,y,z,rx=0,ry=0,rz=0){this.add(m,f(),x,y,z,rx,ry,rz);this.add(m,f(),-x,y,z,rx,-ry,-rz)}
  // keys: [z, half width, bottom, top, squareness, how much narrower at the top]
  loft(keys,pick,nz=64,na=44){keys=keys.map(k=>[...k,...[4,0].slice(k.length-4)]);const z0=keys[0][0],z1=keys.at(-1)[0],P=[],lo=Math.min(...keys.map(k=>k[2])),hi=Math.max(...keys.map(k=>k[3]));
    for(let i=0;i<=nz;i++){const u=i/nz,z=z0+(z1-z0)*(.5-.5*Math.cos(Math.PI*u)),[w,b,t,n=4,tp=0]=curve(keys,z),r=[];
      for(let j=0;j<na;j++){const a=2*Math.PI*j/na,c=Math.cos(a),s=Math.sin(a),e=2/n,x=w*Math.sign(c)*Math.abs(c)**e,v=Math.sign(s)*Math.abs(s)**e,y=(b+t)/2+(t-b)/2*v;r.push([x*(1-tp*(v+1)/2),y,z,(v+1)/2])}P.push(r)}
    const g=new T.BufferGeometry(),pos=[],idx=[];for(const r of P)for(const p of r)pos.push(p[0],p[1],p[2]);
    for(let i=0;i<nz;i++)for(let j=0;j<na;j++){const k=(j+1)%na,a=i*na+j,b=i*na+k,c=(i+1)*na+j,d=(i+1)*na+k;idx.push(a,b,c,b,d,c)}
    for(const [i,f] of[[0,1],[nz,0]]){const c=pos.length/3;let y=0;for(const p of P[i])y+=p[1]/na;pos.push(0,y,P[i][0][2]);for(let j=0;j<na;j++){const a=i*na+j,b=i*na+(j+1)%na;f?idx.push(c,b,a):idx.push(c,a,b)}}
    g.setAttribute('position',new T.Float32BufferAttribute(pos,3));g.setIndex(idx);g.computeVertexNormals();
    const o=g.toNonIndexed(),p=o.attributes.position,q=o.attributes.normal,B={};
    for(let i=0;i<p.count;i+=3){const x=(p.getX(i)+p.getX(i+1)+p.getX(i+2))/3,y=(p.getY(i)+p.getY(i+1)+p.getY(i+2))/3,z=(p.getZ(i)+p.getZ(i+1)+p.getZ(i+2))/3,[w,b,t,,tp]=curve(keys,z),v0=(y-b)/(t-b),m=pick({x,y,z,v:v0,h:(y-lo)/(hi-lo),s:Math.abs(x)/(w*(1-tp*v0)),w:w*(1-tp*v0),nx:q.getX(i),ny:q.getY(i),nz:q.getZ(i)});
      const d=B[m]??=[[],[]];for(let k=i;k<i+3;k++){d[0].push(p.getX(k),p.getY(k),p.getZ(k));d[1].push(q.getX(k),q.getY(k),q.getZ(k))}}
    for(const m in B){const h=new T.BufferGeometry();h.setAttribute('position',new T.Float32BufferAttribute(B[m][0],3));h.setAttribute('normal',new T.Float32BufferAttribute(B[m][1],3));(this.g[m]??=[]).push(h)}return this}
  wheels(x,zs,r,w=.24,arch=1.17,open=false){for(const z of zs)for(const s of[1,-1]){
      if(!open)this.add(MAT.dark,new T.CylinderGeometry(r*arch,r*arch,.1,30),s*(x-.02),r*1.02,z,0,0,Math.PI/2);
      this.add(MAT.dark,new T.CylinderGeometry(r,r,w,28),s*(x-w/2+.06),r,z,0,0,Math.PI/2);
      this.add(MAT.dark,new T.TorusGeometry(r*.86,r*.13,8,28),s*(x+.05),r,z,0,Math.PI/2,0);
      this.add(MAT.rim,new T.CylinderGeometry(r*.2,r*.2,.03,14),s*(x+.075),r,z,0,0,Math.PI/2);
      this.add(MAT.rim,new T.TorusGeometry(r*.66,r*.055,6,26),s*(x+.07),r,z,0,Math.PI/2,0);
      for(let k=0;k<5;k++){const a=k*2*Math.PI/5;this.add(MAT.rim,new T.BoxGeometry(.025,r*.6,r*.15),s*(x+.068),r+Math.cos(a)*r*.38,z+Math.sin(a)*r*.38,a,0,0)}}}
  meshes(paint){const c=new T.Color(paint),mk=(col,o={})=>new T.MeshPhysicalMaterial({color:col,roughness:.5,metalness:0,...o});
    const M=[mk(c,{roughness:.32,metalness:.25,clearcoat:.8,clearcoatRoughness:.15}),mk('#0d1420',{roughness:.08,metalness:.3,clearcoat:1}),mk('#15171b',{roughness:.75}),mk('#b9c0c9',{roughness:.3,metalness:.6}),
      mk('#ff2a2a',{emissive:'#e01010',emissiveIntensity:.9}),mk('#f4f8ff',{emissive:'#cfe0ff',emissiveIntensity:.55}),mk('#2a2e35',{roughness:.55}),mk('#f3efe4',{roughness:.45,clearcoat:.4}),mk('#ffb020',{emissive:'#ff9a00',emissiveIntensity:.9})];
    const G=new T.Group();for(const m in this.g)for(const g of this.g[m]){const h=new T.Mesh(g,M[m]);h.castShadow=h.receiveShadow=true;G.add(h)}return G}
  triangles(){let n=0;for(const m in this.g)for(const g of this.g[m])n+=g.attributes.position.count/3;return n}}
const rb=(w,h,d,r=.04)=>{const s=new T.Shape(),x=w/2-r,y=h/2-r;s.absarc(x,y,r,0,Math.PI/2);s.absarc(-x,y,r,Math.PI/2,Math.PI);s.absarc(-x,-y,r,Math.PI,1.5*Math.PI);s.absarc(x,-y,r,1.5*Math.PI,2*Math.PI);
  const b=Math.min(r,d/3)*.6,g=new T.ExtrudeGeometry(s,{depth:d-2*b,bevelThickness:b,bevelSize:b*.8,bevelSegments:2,curveSegments:4});g.translate(0,0,-(d-2*b)/2);return g};
const {body:B,glass:G,dark:D,rim:R,red:L,white:W,trim:X,accent:A,amber:Y}=MAT;
const FN=[230,150];
const cabin=(front,rear,mid=[],roof=.88,pw=.05,c=B)=>o=>o.h>roof?c:o.h<.07?c:Math.abs(o.nx)<.55?(Math.abs(o.x)/o.w<.86?G:c):o.z<front(o.h)||o.z>rear(o.h)||mid.some(m=>Math.abs(o.z-m)<pw)?c:G;
export const CARS={
 supercar(){const c=new Car();
  c.loft([[-2.3,.66,.2,.42,4],[-2.2,.88,.15,.5,4],[-1.75,1.0,.13,.66,4],[-1.2,1.02,.13,.77,4,.06],[-.4,.99,.13,.8,4,.08],[.5,1.03,.13,.92,4,.08],[1.3,1.1,.14,.98,4,.06],[1.95,1.06,.2,.95,4.5,.04],[2.24,.98,.32,.88,5]],o=>o.v<.1?D:o.z>2.15&&o.v<.62&&o.s<.88?D:B);
  c.loft([[-.98,.55,.7,.78,3,.1],[-.6,.74,.7,.98,3.2,.22],[-.1,.8,.7,1.15,3.4,.28],[.35,.8,.7,1.17,3.4,.3],[1.0,.74,.75,1.08,3.2,.3],[1.75,.55,.8,.95,3,.2]],o=>o.h>.9&&o.z>-.2&&o.z<.6?B:o.z>.6?(o.s>.72?B:Math.floor((o.z-.6)/.14)%2==0?D:B):Math.abs(o.nx)>.6&&(Math.abs(o.z-.6)<.05||o.h<.1)?B:G,...FN);
  c.wheels(1.03,[-1.42],.35);c.wheels(1.1,[1.4],.38,.3);
  c.both(W,()=>rb(.36,.07,.12,.03),.62,.55,-2.08,-.35,.28,0);c.add(L,rb(1.72,.055,.06,.02),0,.8,2.25);
  c.add(D,rb(1.95,.05,.34,.02),0,1.17,2.02,.1);c.both(D,()=>rb(.05,.24,.2,.02),.62,1.05,2.0);
  c.both(D,()=>rb(.05,.2,.6,.02),1.055,.62,.55,0,.12,0);c.both(R,()=>new T.CylinderGeometry(.065,.065,.12,14),.16,.42,2.24,Math.PI/2);
  c.both(B,()=>rb(.2,.11,.12,.04),
.86,.98,-.42);c.add(D,rb(1.8,.05,.4,.02),0,.14,-2.12);return c},
 roadster(){const c=new Car();
  c.loft([[-2.05,.6,.26,.5,3.6],[-1.95,.8,.2,.64,3.6],[-1.4,.92,.17,.82,3.6,.06],[-.6,.93,.17,.9,3.6,.07],[.3,.93,.17,.9,3.6,.07],[1.2,.93,.17,.92,3.4,.08],[1.75,.85,.2,.86,3.4,.06],[2.0,.68,.3,.72,3.4]],o=>o.v<.1?D:Math.abs(o.x)<.68&&o.z>-.42&&o.z<.72&&o.v>.9?D:B,200,120);
  c.add(G,rb(1.44,.42,.03,.12),0,1.07,-.5,-.55);c.add(X,rb(1.52,.05,.05,.02),0,1.26,-.38,-.55);c.both(X,()=>rb(.05,.46,.05,.02),.74,1.07,-.5,-.55);
  for(const s of[1,-1]){c.add(A,rb(.5,.14,.5,.06),s*.34,.9,.12);c.add(A,rb(.5,.55,.15,.07),s*.34,1.06,.42,.2);c.add(A,rb(.24,.15,.1,.05),s*.34,1.38,.5,.2);c.add(R,new T.TorusGeometry(.16,.025,8,20,Math.PI),s*.34,1.1,.66)}
  c.add(D,new T.TorusGeometry(.15,.02,8,22),.34,1.0,-.24,-.35);c.add(X,rb(1.3,.09,.4,.04),0,.93,.95);
  c.wheels(.94,[-1.28,1.22],.33);c.both(W,()=>new T.SphereGeometry(.13,18,12),.62,.62,-1.86);c.both(L,()=>new T.SphereGeometry(.09,16,12),.6,.68,1.92);
  c.both(B,()=>rb(.18,.12,.1,.04),.85,1.0,-.42);c.add(D,rb(.7,.16,.05,.06),0,.42,-2.03);c.both(R,()=>new T.CylinderGeometry(.045,.045,.14,12),.42,.27,2.0,Math.PI/2);return c},
 city(){const c=new Car();
  c.loft([[-1.72,.6,.3,.66,3.4],[-1.62,.76,.22,.82,3.4],[-1.15,.84,.18,.98,3.6,.06],[-.4,.86,.18,1.03,3.8,.06],[.8,.86,.18,1.04,3.8,.06],[1.45,.82,.2,1.02,3.6,.06],[1.72,.68,.34,.92,3.6]],o=>o.v<.1?D:B);
  c.loft([[-.98,.6,.92,1.0,3.2,.1],[-.6,.74,.92,1.26,3.4,.16],[-.1,.8,.92,1.5,3.6,.18],[.6,.8,.92,1.54,3.6,.18],[1.15,.77,.92,1.46,3.6,.18],[1.58,.66,.92,1.12,3.4,.12]],cabin(h=>-.74+.62*h,h=>1.4-.3*h,[.36]),...FN);
  c.wheels(.86,[-1.1,1.12],.31,.2);c.both(W,()=>new T.SphereGeometry(.14,18,12),.54,.74,-1.6);c.both(L,()=>rb(.12,.24,.08,.05),.62,.8,1.67,0,-.3,0);
  c.add(A,rb(1.3,.07,.06,.03),0,.44,-1.72);c.add(A,rb(1.36,.07,.06,.03),0,.46,1.72);c.both(A,()=>rb(.15,.12,.1,.05),.83,1.1,-.42);return c},
 offroad(){const c=new Car();
  c.loft([[-2.12,.88,.46,1.02,8],[-2.05,.92,.44,1.08,8],[-1.0,.94,.44,1.14,8,.02],[.5,.94,.44,1.16,8,.02],[1.95,.94,.44,1.16,8,.02],[2.02,.9,.48,1.12,8]],o=>o.v<.14?D:B);
  c.loft([[-.82,.84,1.1,1.16,8,.03],[-.66,.86,1.1,1.86,8,.05],[-.4,.87,1.1,1.95,8,.06],[1.7,.87,1.1,1.95,8,.06],[1.96,.86,1.1,1.88,8,.05]],cabin(h=>-.66,h=>1.84,[.2,1.02],.88,.07),...FN);
  c.wheels(1.0,[-1.36,1.36],.43,.3,1.13);for(const z of[-1.36,1.36])c.both(D,()=>rb(.2,.07,1.1,.03),1.0,.95,z);
  c.both(W,()=>new T.CylinderGeometry(.13,.13,.06,20),.62,.86,-2.12,Math.PI/2);c.add(D,rb(.8,.24,.05,.05),0,.86,-2.12);c.add(D,rb(1.9,.17,.16,.05),0,.55,-2.2);c.add(D,rb(1.86,.17,.14,.05),0,.55,2.08);
  c.both(L,()=>rb(.12,.26,.05,.03),.8,.92,2.03);c.add(D,new T.CylinderGeometry(.38,.38,.2,28),.08,1.16,2.14,Math.PI/2);c.add(R,new T.CylinderGeometry(.2,.2,.03,20),.08,1.16,2.25,Math.PI/2);
  c.both(D,()=>rb(.05,.06,2.1,.02),.76,2.02,.62);for(const z of[-.3,.15,.6,1.05,1.5])c.add(D,rb(1.5,.04,.06,.015),0,2.04,z);c.both(D,()=>rb(.14,.2,.1,.04),.95,1.26,-.6);return c},
 camper(){const c=new Car();
  c.loft([[-2.2,.72,.38,1.02,4.5],[-2.1,.86,.28,1.12,4.5],[-1.7,.92,.24,1.18,5,.02],[2.0,.92,.24,1.18,5,.02],[2.2,.84,.32,1.12,5]],o=>o.v<.1?D:B);
  c.loft([[-2.12,.74,1.08,1.2,4.5,.06],[-1.92,.84,1.08,1.62,5,.1],[-1.55,.88,1.08,1.92,5,.12],[-.8,.89,1.08,1.98,5,.12],[1.8,.89,1.08,1.98,5,.12],[2.14,.82,1.08,1.84,5,.1]],
    cabin(h=>-1.86+.16*h,h=>1.98,[-1.2,-.4,.42,1.22],.8,.06,A),...FN);
  c.add(A,rb(1.5,.07,3.65,.03),0,1.2,0);c.add(B,rb(1.36,.12,2.3,.05),0,2.0,.35);
  c.wheels(.94,[-1.4,1.34],.33,.22);c.both(W,()=>new T.SphereGeometry(.15,18,12),.54,.84,-2.13);c.add(A,rb(1.62,.1,.09,.04),0,.42,-2.22);c.add(A,rb(1.62,.1,.09,.04),0,.42,2.22);
  c.both(L,()=>rb(.13,.26,.08,.05),.66,.82,2.2);c.both(R,()=>rb(.05,.2,.12,.02),.95,1.36,-1.66);return c},
 taxi(){const c=new Car();
  c.loft([[-2.25,.66,.3,.76,3.8],[-2.14,.8,.22,.9,3.8],[-1.5,.88,.2,1.0,4,.05],[-.7,.92,.19,1.05,4.4,.05],[1.6,.92,.19,1.06,4.4,.05],[2.1,.86,.22,1.02,4.2,.05],[2.28,.74,.34,.92,4]],o=>o.v<.1?D:B);
  c.loft([[-1.0,.7,.98,1.04,4,.05],[-.72,.8,.98,1.5,4.4,.1],[-.35,.83,.98,1.76,4.6,.12],[.3,.84,.98,1.82,4.6,.12],[1.4,.84,.98,1.8,4.6,.12],[1.86,.8,.98,1.6,4.4,.12],[2.06,.72,.98,1.12,4,.08]],cabin(h=>-.84+.5*h,h=>1.86-.2*h,[-.02,.98]),...FN);
  c.add(Y,rb(.52,.13,.16,.05),0,1.87,-.3);c.wheels(.91,[-1.42,1.42],.34,.22);
  c.both(W,()=>new T.SphereGeometry(.13,18,12),.52,.7,-2.2);c.add(R,rb(.56,.36,.06,.05),0,.66,-2.25);c.add(D,rb(.44,.26,.07,.04),0,.66,-2.26);c.add(X,rb(1.56,.1,.09,.04),0,.4,-2.27);c.add(X,rb(1.56,.1,.09,.04),0,.4,2.29);
  c.both(L,()=>rb(.12,.26,.08,.04),.6,.72,2.28);c.both(B,()=>rb(.17,.13,.1,.05),.9,1.16,-.5);return c},
 lorry(){const c=new Car();
  c.loft([[-3.0,.92,.42,1.3,7],[-2.9,.98,.36,2.3,7,.03],[-2.6,1.0,.34,2.62,7,.05],[-1.4,1.0,.34,2.66,7,.05],[-1.25,.98,.4,2.6,7,.05]],o=>o.y<.52?D:o.z<-2.62&&Math.abs(o.nx)<.6&&o.y>1.42&&o.y<2.3&&Math.abs(o.x)<.86?G:Math.abs(o.nx)>.6&&o.y>1.42&&o.y<2.22&&o.z>-2.58&&o.z<-1.75?G:B,300,170);
  c.add(A,rb(2.1,2.25,4.35,.06),0,2.0,1.1);c.add(X,rb(1.0,.2,5.2,.05),0,.68,.4);c.both(X,()=>rb(.05,.34,2.0,.02),1.0,.68,.45);
  c.wheels(1.0,[-2.2,2.0],.46,.3,1.12);c.wheels(1.0,[2.95],.46,.3,1.0,true);c.both(W,()=>rb(.32,.16,.06,.05),.66,.72,-3.02);c.add(D,rb(1.3,.3,.06,.05),0,1.12,-2.99,-.05);
  c.both(L,()=>rb(.34,.13,.05,.03),.78,.72,3.3);c.add(X,rb(2.0,.12,.1,.04),0,.5,3.3);c.both(D,()=>rb(.12,.4,.1,.04),1.12,1.85,-2.72);c.both(Y,()=>rb(.16,.06,.05,.02),.6,2.66,-2.55);c.add(X,rb(.03,2.0,.02,.01),0,2.0,3.29);return c},
 racer(){const c=new Car();
  c.loft([[-2.75,.09,.24,.34,3],[-2.0,.16,.2,.46,3.2],[-1.2,.27,.14,.6,3.4],[-.5,.36,.1,.7,3.6],[.2,.38,.1,.7,3.4],[1.2,.26,.12,.66,3.2],[2.3,.12,.2,.46,3]],o=>((o.x/.23)**2+((o.z+.2)/.36)**2<1)&&o.v>.6?D:B,...FN);
  c.loft([[.02,.1,.6,.68,3],[.12,.17,.6,1.0,3,.2],[.5,.17,.6,1.02,3,.3],[1.3,.09,.55,.82,3,.3],[2.1,.03,.45,.6,3]],o=>o.z<.14?D:B);
  c.both(B,()=>{const k=new Car();k.loft([[-.55,.1,.14,.5,4],[-.4,.26,.1,.58,4],[.3,.3,.1,.54,4],[1.3,.16,.1,.38,4],[1.7,.05,.12,.24,4]],()=>0,36,28);return k.g[0][0]},.56,0,0);
  c.add(D,rb(1.5,.05,3.2,.02),0,.09,.1);c.wheels(.96,[-1.72,1.68],.36,.4,1,true);
  c.add(B,rb(1.9,.035,.34,.015),0,.2,-2.72,.08);c.add(A,rb(1.8,.03,.16,.012),0,.29,-2.6,.3);c.both(D,()=>rb(.03,.24,.5,.01),.95,.26,-2.68);
  c.add(B,rb(1.35,.04,.36,.015),0,.98,2.3,.12);c.add(A,rb(1.35,.035,.16,.012),0,1.08,2.45,.4);c.both(D,()=>rb(.035,.62,.52,.01),.68,.82,2.32);
  for(const z of[-1.72,1.68])c.both(D,()=>rb(.62,.03,.05,.01),.52,.4,z,0,0,-.05);
  c.add(A,new T.SphereGeometry(.15,20,14),0,.82,-.12);c.add(D,rb(.24,.07,.1,.03),0,.83,-.24);c.add(D,new T.TorusGeometry(.27,.03,8,24,Math.PI),0,.7,-.12,-Math.PI/2+.35,0,0);c.add(D,rb(.04,.3,.05,.015),0,.76,-.42,.5);c.add(L,rb(.12,.1,.04,.02),0,.5,2.42);return c},
};
