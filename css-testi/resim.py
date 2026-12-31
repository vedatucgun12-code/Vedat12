from PIL import Image
import base64, io, sys
try:
    b = io.BytesIO(); Image.open('s.png').convert('RGB').resize((270, 600)).save(b, 'JPEG'); s = base64.b64encode(b.getvalue()).decode()
    for k in range(0, len(s), 2000): print('IMG', sys.argv[1], k // 2000, s[k:k + 2000])
except Exception as e: print('resim yok', e)
