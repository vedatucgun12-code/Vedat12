import sys
exec(open('apk-inceleme/ui.py').read().split('\nversion()\nlaunch()')[0])
adb('logcat', '-c')
adb('shell', 'settings', 'put', 'system', 'user_rotation', '0')
for name, pat in (('YouTube', r'^YouTube'), ('TV', r'^TV'), ('Radyo', r'^Radyo'), ('Web', r'^Web')):
    launch(); ok = tap(pat, 2); time.sleep(15); shot('v277-b-' + name)
    print('SONUC bolum', name, 'acildi' if ok else 'BULUNAMADI', '| calisiyor' if adb('shell', 'pidof', PKG).strip() else '| KAPANDI', flush=True)
