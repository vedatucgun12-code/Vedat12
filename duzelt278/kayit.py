from perfetto.trace_processor import TraceProcessor
tp=TraceProcessor(trace='/tmp/a.pftrace')
q=lambda s:list(tp.query(s))
u=q("select upid,pid from process where name like 'me.aap.fermata.auto%' order by upid desc")
print([ (x.upid,x.pid) for x in u]); up=u[0].upid
t0=q(f"select min(s.ts) t from thread_state s join thread t using(utid) where t.upid={up}")[0].t
print('--- main thread slices > 8 ms (ust seviye 0-5)')
for r in q(f"select s.ts,s.dur,s.depth,s.name from slice s join thread_track k on s.track_id=k.id join thread t using(utid) where t.upid={up} and t.is_main_thread=1 and s.dur>8000000 and s.depth<9 order by s.ts limit 260"):
    print(f"IZ {(r.ts-t0)/1e6:8.0f} {r.dur/1e6:7.0f} {'. '*r.depth}{r.name[:130]}")
print('--- thread cpu')
for r in q(f"select t.name,sum(s.dur)/1e6 ms from sched s join thread t using(utid) where t.upid={up} and s.ts<{t0}+8000000000 group by t.utid order by ms desc limit 22"): print('CPU',r.name,round(r.ms))
print('--- main states ilk 5 sn')
for r in q(f"select s.state,sum(s.dur)/1e6 ms from thread_state s join thread t using(utid) where t.upid={up} and t.is_main_thread=1 and s.ts<{t0}+5000000000 group by s.state"): print('DURUM',r.state,round(r.ms))
print('--- surecler')
for r in q("select name,start_ts from process where start_ts is not null order by start_ts"):
    if r.start_ts>t0-1e9: print('SUREC',round((r.start_ts-t0)/1e6),r.name)
print('--- sayfa')
for r in q(f"select s.ts,s.dur,s.name,p.name pn,t.name tn from slice s join thread_track k on s.track_id=k.id join thread t using(utid) join process p using(upid) where s.dur>30000000 and t.is_main_thread=0 and (p.upid={up} or p.name like '%webview%') order by s.ts limit 80"): print('YAN',round((r.ts-t0)/1e6),round(r.dur/1e6),r.pn[-20:],r.tn,r.name[:90])

print('--- sayfa islemi, ana is parcacigi')
for r in q(f"select s.ts,s.dur,s.depth,s.name,p.name pn from slice s join thread_track k on s.track_id=k.id join thread t using(utid) join process p using(upid) where s.dur>6000000 and t.is_main_thread=0 and p.name like '%sandboxed%' and t.name like 'CrRendererMain%' order by s.ts limit 160"): print('SAYFA',round((r.ts-t0)/1e6),round(r.dur/1e6),'. '*min(r.depth,8)+r.name[:110])
for r in q(f"select t.name,p.name pn,sum(s.dur)/1e6 ms from sched s join thread t using(utid) join process p using(upid) where p.name like '%sandboxed%' group by t.utid order by ms desc limit 12"): print('SAYFACPU',r.name,round(r.ms))
