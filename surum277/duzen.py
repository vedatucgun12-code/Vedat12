import sys
exec(open('surum277/harita.py').read().split("adb('logcat', '-c')")[0].replace("tag = sys.argv[1]", "tag = 'v277'"))
launch(); time.sleep(15); shot('v277-0-guncelleme-sonrasi'); print('SONUC guncelleme sonrasi kendi duzeni, haritasi ve pusulasi:', comp(), flush=True)
press(r'^Pusula'); time.sleep(4); shot('v277-0-ana-sayfa-kuzey'); print('SONUC ana sayfa pusula:', comp()); press(r'^Pusula'); time.sleep(2)
go['move'] = False; time.sleep(18)
# back to the usual home for the other checks
press(r'^Ayarlar$'); time.sleep(3); tap(r'^Arabadaki ana sayfa'); time.sleep(3); press(r'^Telefon ekranı'); time.sleep(2)
for _ in range(4): adb('shell', 'input', 'swipe', '540', '2000', '540', '1200', '300'); time.sleep(.5)
press(r'^Sıfırla$'); time.sleep(1); press(r'^Bitti$'); time.sleep(3); go['run'] = False
