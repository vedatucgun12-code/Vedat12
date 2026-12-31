# Draws the same place with the look before and after, from the real OpenFreeMap tiles, with MapLibre GL JS.
import asyncio, json, re, base64, io, urllib.request, sys
from playwright.async_api import async_playwright
from PIL import Image
look=json.load(open('fermata/src/main/assets/vedat/harita.json'))['rules']
old=[['^background$',{'background-color':'#0b0c0e'}],['^water$',{'fill-color':'#0f1722'}],['^building$',{'fill-color':'#1a1c21'}],['^(landuse|landcover)',{'fill-color':'#0e0f11'}],
 ['^(highway|road_pier|railway)',{'line-color':'#3d424b'}],['^highway_.*(motorway|major)',{'line-color':'#6a727e'}],['casing',{'line-color':'#07080a'}],
 ['^(place_|water_name)',{'text-color':'#f2f4f8','text-halo-color':'#050607','text-halo-width':1.4}],['^highway_name',{'text-color':'#c9ced8','text-halo-color':'#050607','text-halo-width':1.4}],['^highway_name_other|^place|^water_name',{'text-field':['coalesce',['get','name:tr'],['get','name']]}]]
new=[[r['id'],r['set']] for r in look]
html='''<html><link rel=stylesheet href="https://unpkg.com/maplibre-gl@4.7.1/dist/maplibre-gl.css"><script src="https://unpkg.com/maplibre-gl@4.7.1/dist/maplibre-gl.js"></script><style>body{margin:0;background:#000}#m{width:100vw;height:100vh}</style><div id=m></div></html>'''
P=[('cizre',42.187,37.327,16.6,55,384,700),('siirt',41.945,37.932,16.6,55,384,700),('istanbul',28.977,41.037,16.6,55,384,700),('kavsak',32.854,39.920,15.8,55,384,700),('arac',32.854,39.920,15,55,800,480),('kuzey',41.945,37.932,16.6,30,800,480),('genel',29.0,41.05,12,0,384,700)]
async def main():
  async with async_playwright() as p:
    b=await p.chromium.launch(args=['--use-gl=angle','--use-angle=swiftshader','--enable-webgl','--ignore-gpu-blocklist'])
    for n,lon,lat,z,t,w,h in P:
      out=[]
      for name,rules in(('once',old),('sonra',new)):
        pg=await b.new_page(viewport={'width':w,'height':h},device_scale_factor=2); errs=[]
        pg.on('console',lambda m:errs.append(m.text[:200]) if m.type in('error','warning') else None); pg.on('pageerror',lambda e:errs.append(str(e)[:200]))
        await pg.set_content(html); await pg.wait_for_function('window.maplibregl',timeout=30000)
        r=await pg.evaluate('''([rules,lon,lat,z,t])=>new Promise(ok=>{var m=window.m=new maplibregl.Map({container:'m',style:'https://tiles.openfreemap.org/styles/dark',center:[lon,lat],zoom:z,pitch:t,bearing:30,attributionControl:false});
          var bad=[];m.on('error',e=>bad.push(String(e.error&&e.error.message).slice(0,160)));
          m.on('style.load',()=>{var L=m.getStyle().layers;rules.forEach(([id,set])=>L.forEach(l=>{if(!new RegExp(id).test(l.id))return;for(var k in set){try{var layout=/^(line-cap|line-join|line-sort-key|symbol-|text-(field|size|padding|max-angle|letter|transform|pitch))/.test(k);
            if((l.type==='fill'&&!/^fill/.test(k))||(l.type==='line'&&!/^line/.test(k))||(l.type==='symbol'&&!/^(text|icon|symbol)/.test(k))||(l.type==='background'&&!/^back/.test(k)))continue;
            layout?m.setLayoutProperty(l.id,k,set[k]):m.setPaintProperty(l.id,k,set[k])}catch(e){bad.push(l.id+' '+k+' '+e.message)}}}))
            var ended=()=>{var f=m.queryRenderedFeatures({layers:['highway_name_other']});ok({bad:bad.slice(0,6),isim:f.length,farkli:new Set(f.map(x=>x.properties.name)).size})};m.once('idle',()=>setTimeout(ended,800))})})''',[rules,lon,lat,z,t])
        im=Image.open(io.BytesIO(await pg.screenshot())).convert('RGB'); out.append(im); print('SONUC harita',n,name,r,[e for e in errs if 'GL Driver' not in e][:3],flush=True); await pg.close()
      o=Image.new('RGB',(out[0].width*2+16,out[0].height),'#888'); o.paste(out[0],(0,0)); o.paste(out[1],(out[0].width+16,0)); o=o.resize((o.width*5//8,o.height*5//8),Image.LANCZOS)
      f=io.BytesIO(); o.save(f,'JPEG',quality=82); s=base64.b64encode(f.getvalue()).decode()
      for i in range(0,len(s),3000): print('IMG',n,i//3000,s[i:i+3000])
    await b.close()
asyncio.run(main())
