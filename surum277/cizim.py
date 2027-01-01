# Same place, same moment, with the 275 and the 277 APK: does this emulator draw the arrow and the road names at all?
import sys, os
exec(open('surum277/harita.py').read().split("adb('logcat', '-c')")[0].replace("def feed():", "def eskifeed():").replace("threading.Thread(target=feed, daemon=True).start()", ""))
import math, datetime
P = {'lat': 37.3270, 'lon': 42.1870, 'crs': 60.0, 'v': 0.0}
def dm(x, n): d = int(abs(x)); return f'{d:0{n}d}{(abs(x) - d) * 60:08.5f}'
def nmea(s):
    c = 0
    for ch in s: c ^= ord(ch)
    return f'${s}*{c:02X}'
def feed():
    while go['run']:
        d = P['v'] / 3.6; P['lat'] += d * math.cos(math.radians(P['crs'])) / 111195; P['lon'] += d * math.sin(math.radians(P['crs'])) / 111195 / math.cos(math.radians(P['lat']))
        t = datetime.datetime.utcnow(); hms, day = t.strftime('%H%M%S.00'), t.strftime('%d%m%y'); la, lo = dm(P['lat'], 2), dm(P['lon'], 3)
        if os.environ.get('NMEA', '1') == '1':
            for s in (f"GPGGA,{hms},{la},N,{lo},E,1,10,1.0,400.0,M,0.0,M,,", f"GPRMC,{hms},A,{la},N,{lo},E,{P['v'] / 1.852:.1f},{P['crs']:.1f},{day},,,A"):
                r = subprocess.run(['adb', 'emu', 'geo', 'nmea', nmea(s)], capture_output=True)
        else: subprocess.run(['adb', 'emu', 'geo', 'fix', f"{P['lon']:.6f}", f"{P['lat']:.6f}", '400', '9', f"{P['v'] / 1.852:.1f}"], capture_output=True)
        time.sleep(1)
threading.Thread(target=feed, daemon=True).start()
adb('shell', 'settings', 'put', 'secure', 'immersive_mode_confirmations', 'confirmed')
launch(); press(r'^Harita'); time.sleep(3); tap(r'^Kabul et', 0); time.sleep(5); waitmap(); time.sleep(25)
if not loc(): os.environ['NMEA'] = '0'; time.sleep(8)
print('SONUC', tag, 'konum', loc(), flush=True); shot(f'{tag}-c1-duruyor')
P['v'] = 36.0; time.sleep(20); print('SONUC', tag, 'giderken', loc(), flush=True); shot(f'{tag}-c2-gidiyor')
if new:
    wake(); press(r'^Pusula'); time.sleep(5); shot(f'{tag}-c3-kuzey'); print('SONUC', comp()); wake(); press(r'^Pusula'); time.sleep(5); shot(f'{tag}-c4-surus'); print('SONUC', comp(), flush=True)
go['run'] = False
