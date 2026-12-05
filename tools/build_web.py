"""Construye www/index.html (versión app) a partir de web/nana-rifa.html (versión web de un solo archivo).
- Usa fuentes y GSAP locales (funciona sin internet).
- Carga capacitor.js y native.js (puente nativo Android).
Uso: python3 tools/build_web.py
"""
import os, shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
src = open(os.path.join(ROOT, 'web/nana-rifa.html'), encoding='utf-8').read()


def rep(a, b):
    global src
    assert src.count(a) == 1, f'No encontrado o repetido: {a[:60]}'
    src = src.replace(a, b)


rep('<link rel="preconnect" href="https://fonts.googleapis.com">\n', '')
rep('<link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>\n', '')
rep('<link href="https://fonts.googleapis.com/css2?family=Orbitron:wght@500;700;900&family=Inter:wght@400;500;600;700;800&display=swap" rel="stylesheet">',
    '<link href="fonts.css" rel="stylesheet">')
rep('<script src="https://cdnjs.cloudflare.com/ajax/libs/gsap/3.12.5/gsap.min.js"></script>',
    '<script src="capacitor.js"></script>\n<script src="gsap.min.js"></script>')
rep('<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">',
    '<meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1, user-scalable=no, viewport-fit=cover">')
rep('</body>', '<script src="native.js"></script>\n</body>')

open(os.path.join(ROOT, 'www/index.html'), 'w', encoding='utf-8').write(src)
cap = os.path.join(ROOT, 'node_modules/@capacitor/core/dist/capacitor.js')
if os.path.exists(cap):
    shutil.copy(cap, os.path.join(ROOT, 'www/capacitor.js'))
print('www/index.html listo')
