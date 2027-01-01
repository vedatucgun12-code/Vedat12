# a new installation, again and again, 278 and 279 in turn: is the app alive behind the first question, and if not, what ended it?
import subprocess, time, re
P = 'me.aap.fermata.auto.vedatapp'
def sh(*a): return subprocess.run(['adb', 'shell', *a], capture_output=True, text=True, timeout=90).stdout
for k in range(4):
    for v in ('280', '281'):
        subprocess.run(['adb', 'uninstall', P], capture_output=True); time.sleep(4); subprocess.run(['adb', 'logcat', '-c']); subprocess.run(['adb', 'logcat', '-b', 'crash', '-c'])
        subprocess.run('adb install --no-streaming -g apk%s/*.apk' % v, shell=True, capture_output=True); time.sleep(5)
        sh('am', 'start', '-a', 'android.intent.action.MAIN', '-c', 'android.intent.category.LAUNCHER', '-n', P + '/me.aap.fermata.ui.activity.MainActivity'); pids = []
        for s in range(18): time.sleep(2); pids.append(sh('pidof', P).strip() or '-')
        why = [x[:200] for x in subprocess.run(['adb', 'logcat', '-d', '-b', 'events,system,crash'], capture_output=True, text=True, errors='replace').stdout.splitlines() if P in x and re.search(r'am_kill|am_proc_died|am_crash|am_anr|Killing|has died|FATAL', x)]
        print('SONUC yenimi', v, k, pids, why[:5], flush=True)
