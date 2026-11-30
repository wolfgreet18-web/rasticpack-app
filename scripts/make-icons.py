# Generates Android launcher icons (gold R on black) into android/app/src/main/res
import os
from PIL import Image, ImageDraw
res='android/app/src/main/res'
logo=Image.open('resources/logo_R.png').convert('RGBA')
dens={'mdpi':1,'hdpi':1.5,'xhdpi':2,'xxhdpi':3,'xxxhdpi':4}
def place(size,frac):
    c=Image.new('RGBA',(size,size),(0,0,0,0)); s=int(size*frac)
    l=logo.resize((s,s),Image.LANCZOS); c.paste(l,((size-s)//2,(size-s)//2),l); return c
for d,m in dens.items():
    p=f'{res}/mipmap-{d}'; os.makedirs(p,exist_ok=True)
    fg=int(108*m); place(fg,0.56).save(f'{p}/ic_launcher_foreground.png')
    s=int(48*m)
    base=Image.new('RGBA',(s,s),(0,0,0,255)); base.alpha_composite(place(s,0.72))
    base.save(f'{p}/ic_launcher.png')
    mask=Image.new('L',(s,s),0); ImageDraw.Draw(mask).ellipse((0,0,s-1,s-1),fill=255)
    r=Image.new('RGBA',(s,s),(0,0,0,0)); r.paste(base,(0,0),mask); r.save(f'{p}/ic_launcher_round.png')
os.makedirs(f'{res}/values',exist_ok=True)
open(f'{res}/values/ic_launcher_background.xml','w').write('<?xml version="1.0" encoding="utf-8"?>\n<resources>\n    <color name="ic_launcher_background">#000000</color>\n</resources>\n')
print('icons ok')
