export function hexToHsv(hex) {
  const [r,g,b]=hex.slice(1,7).match(/../g).map(v=>parseInt(v,16)/255);
  const max=Math.max(r,g,b),min=Math.min(r,g,b),d=max-min;
  let h=0;
  if(d)h=60*(max===r?((g-b)/d+6)%6:max===g?(b-r)/d+2:(r-g)/d+4);
  return [h,max?d/max:0,max];
}
export function hsvToHex(h,s,v) {
  const c=v*s,x=c*(1-Math.abs((h%360)/60%2-1)),m=v-c,a=h%360;
  const rgb=a<60?[c,x,0]:a<120?[x,c,0]:a<180?[0,c,x]:a<240?[0,x,c]:a<300?[x,0,c]:[c,0,x];
  return '#'+rgb.map(n=>Math.round((n+m)*255).toString(16).padStart(2,'0')).join('').toUpperCase();
}
export function interpolateColor(a,b,t){
  const values=[a,b].map(c=>(c.slice(1)+(c.length===7?'FF':'')).match(/../g).map(n=>parseInt(n,16)));
  const result=values[0].map((v,i)=>Math.round(v+(values[1][i]-v)*t).toString(16).padStart(2,'0')).join('').toUpperCase();
  return '#'+(result.endsWith('FF')?result.slice(0,6):result);
}
