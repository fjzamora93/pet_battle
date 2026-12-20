"""Hoja de la garza bueyera (`pet_garza.png`), a partir de la del martín pescador.

Es la única especie que, además de repintarse (ver recolor_species.py), cambia de forma: la garza
es larga y estilizada. Se parte del martín pescador porque ya tiene el pico largo de daga.
1. **Repinta** todo de blanco (zonas de color, como recolor_species.py), salvo los ojos.
2. **Pico amarillo**: en el martín pescador el pico y las pupilas son del mismo negro, así que el
   pico se busca por posición (`parts`). Los ojos son lo oscuro "gordo" (a 4,5 px o más del
   borde) o los brillos rodeados de pupila, en la mitad de arriba y como mucho dos por casilla.
   De perfil (mira a la izquierda), el pico es lo oscuro sin color alargado más a la izquierda;
   de frente, lo oscuro sin color centrado entre los ojos, a su altura o algo más abajo.
3. **Patas amarillas**: lo naranja fino de la franja de abajo que llega al suelo.
4. **Forma** (`reshape`): en cada casilla el pájaro se estrecha (× 0,86) y se alarga (× 1,12),
   y en las vistas de pie y de vuelo de perfil (filas 0 a 3) las patas se estiran × 3,2. Lo más
   bajo del pájaro se queda donde estaba; si no cabe, se encoge entero.

Uso (desde la raíz del repositorio):
    python3 tools/bird_sprites/garza_bueyera.py
Ver docs/sprites-de-pajaros.md.
"""
import os

import cv2
import numpy as np
from PIL import Image

from recolor_species import CELL, DRAWABLE, recolor, zone

# Color del pico y de las patas.
BEAK = (240, 190, 40)
LEGS = (214, 170, 60)


def parts(im):
    """Máscaras del martín pescador: pico, patas y ojos (lo que se conserva de ellos), y su Lab."""
    a=im[...,3]>100
    lab=cv2.cvtColor(im[...,:3].astype(np.float32)/255,cv2.COLOR_RGB2LAB)
    L=lab[...,0]; ch=np.hypot(lab[...,1],lab[...,2])
    dark=(L<24)&(im[...,3]>200)
    hl=((L>85)&(ch<14)&a).astype(np.uint8)
    n,lbl,st,_=cv2.connectedComponentsWithStats(hl,8)
    # Un brillo de ojo está rodeado de pupila: casi todo lo que lo rodea es oscuro.
    ok=[]
    for k in range(1,n):
        if st[k,4]>60: continue
        x,y,w,h=st[k,:4]
        sl=(slice(max(0,y-4),y+h+4),slice(max(0,x-4),x+w+4))
        comp=(lbl[sl]==k).astype(np.uint8)
        ring=(cv2.dilate(comp,np.ones((5,5),np.uint8))>0)&(comp==0)
        if ring.sum() and dark[sl][ring].mean()>0.3: ok.append(k)
    hl=np.isin(lbl,ok)
    disk=lambda r: cv2.getStructuringElement(cv2.MORPH_ELLIPSE,(2*r+1,2*r+1))
    # Pupilas: lo oscuro "gordo" (el pico es más fino): centro a 4,5 px o más del borde de lo
    # oscuro (contando los brillos como pupila).
    pupil=(dark|hl).astype(np.uint8)
    core=cv2.distanceTransform(pupil,cv2.DIST_L2,5)>=4.5
    core|=hl
    # Solo hay ojos en las vistas con cara (perfil y frente), en la mitad de arriba del pájaro.
    face=np.zeros_like(core)
    for r in (0, 1, 2, 3, 6):
        for c in range(im.shape[1]//CELL):
            sl=(slice(r*CELL,(r+1)*CELL),slice(c*CELL,(c+1)*CELL))
            ys=np.nonzero(a[sl].any(1))[0]
            if len(ys):
                y0,y1=ys.min(),ys.max()+1
                face[r*CELL+y0:r*CELL+int(y0+(y1-y0)*0.55),c*CELL:(c+1)*CELL]=True
    core&=face
    # Como mucho dos ojos por casilla: los dos blobs más altos, a la misma altura.
    keepc=np.zeros_like(core)
    for r in range(im.shape[0]//CELL):
        for c in range(im.shape[1]//CELL):
            sl=(slice(r*CELL,(r+1)*CELL),slice(c*CELL,(c+1)*CELL))
            n4,l4,s4,cen=cv2.connectedComponentsWithStats(core[sl].astype(np.uint8),8)
            if n4<=1: continue
            order=sorted(range(1,n4),key=lambda k: cen[k][1])
            first=order[0]; keepc[sl]|=(l4==first)
            for k in order[1:2]:
                if abs(cen[k][1]-cen[first][1])<=12: keepc[sl]|=(l4==k)
    core=keepc
    eye=cv2.dilate(core.astype(np.uint8),disk(9))>0
    neareye=cv2.dilate(core.astype(np.uint8),disk(48))>0
    noteye=~(cv2.dilate(core.astype(np.uint8),disk(13))>0)
    beak=(L<40)&(ch<16)&(im[...,3]>200)&noteye&neareye
    beak=cv2.morphologyEx(beak.astype(np.uint8),cv2.MORPH_OPEN,np.ones((3,3),np.uint8))>0
    # En cada casilla, solo el trozo más grande (el pico; lo demás son plumas oscuras).
    keep=np.zeros_like(beak)
    for r in range(im.shape[0]//CELL):
        for c in range(im.shape[1]//CELL):
            sl=(slice(r*CELL,(r+1)*CELL),slice(c*CELL,(c+1)*CELL))
            cand=beak[sl]
            profile = r in (0, 1, 2) or (r == 5 and c in (0, 1, 5, 6, 7))
            if profile:
                # De perfil (mira a la izquierda) el pico es lo oscuro y sin color más alargado y
                # más a la izquierda.
                neutral=(L[sl]<40)&(ch[sl]<16)&(im[sl][...,3]>200)&noteye[sl]
                cand=cv2.morphologyEx(neutral.astype(np.uint8),cv2.MORPH_OPEN,np.ones((3,3),np.uint8))>0
                n3,l3,s3,_=cv2.connectedComponentsWithStats(cand.astype(np.uint8),8)
                cand=np.zeros_like(cand)
                for k in range(1,n3):
                    if s3[k,4]<20: continue
                    pts=np.column_stack(np.nonzero(l3==k)).astype(np.float32)
                    (_, (w_, h_), _)=cv2.minAreaRect(pts)
                    if max(w_,h_)>=2.2*max(1.0,min(w_,h_)): cand|=(l3==k)
            n2,l2,s2,cen2=cv2.connectedComponentsWithStats(cand.astype(np.uint8),8)
            if n2>1 and profile:
                big=[k for k in range(1,n2) if s2[k,4]>=20]
                if big: keep[sl]|=(l2==min(big,key=lambda k: cen2[k][0]))
            elif r in (3, 6) or (r == 5 and c in (2, 3, 4)):
                # De frente: el pico es lo oscuro y sin color centrado entre los ojos, a su altura
                # o algo más abajo (los párpados cerrados y las plumas oscuras quedan a los lados).
                ys=np.nonzero(a[sl].any(1))[0]; xs=np.nonzero(a[sl].any(0))[0]
                if not len(ys): continue
                ey,ex=np.nonzero(core[sl])
                tx=ex.mean() if len(ex) else (xs.min()+xs.max())/2
                ty=(ey.mean()+6) if len(ey) else ys.min()+(ys.max()-ys.min())*0.45
                neutral=(L[sl]<45)&(ch[sl]<16)&(im[sl][...,3]>200)&~eye[sl]
                n2,l2,s2,cen2=cv2.connectedComponentsWithStats(
                    cv2.morphologyEx(neutral.astype(np.uint8),cv2.MORPH_OPEN,np.ones((3,3),np.uint8)),8)
                big=[k for k in range(1,n2) if s2[k,4]>=12]
                if big:
                    k=min(big,key=lambda k: 2*abs(cen2[k][0]-tx)+abs(cen2[k][1]-ty))
                    keep[sl]|=(l2==k)
    beak=keep
    # Engorda un poco el pico hacia lo grisáceo de su borde.
    beak=(cv2.dilate(beak.astype(np.uint8),disk(1))>0)&(L<45)&~eye&a
    thick=cv2.morphologyEx(a.astype(np.uint8),cv2.MORPH_OPEN,disk(5))>0
    hue=np.degrees(np.arctan2(lab[...,2],lab[...,1]))
    legs=(ch>25)&(hue>30)&(hue<80)&~thick&a
    # Solo en la franja de abajo de cada pájaro (lo naranja fino de los lados son plumas).
    low=np.zeros_like(legs)
    for r in range(im.shape[0]//CELL):
        for c in range(im.shape[1]//CELL):
            sl=(slice(r*CELL,(r+1)*CELL),slice(c*CELL,(c+1)*CELL))
            ys=np.nonzero(a[sl].any(1))[0]
            if len(ys):
                y0,y1=ys.min(),ys.max()+1
                band=np.zeros((CELL,CELL),bool); band[int(y1-(y1-y0)*0.25):y1]=True
                low[sl]=band
    legs&=low
    # Y que lleguen hasta abajo del todo (las patas tocan el suelo).
    keepl=np.zeros_like(legs)
    for r in range(im.shape[0]//CELL):
        for c in range(im.shape[1]//CELL):
            sl=(slice(r*CELL,(r+1)*CELL),slice(c*CELL,(c+1)*CELL))
            ys=np.nonzero(a[sl].any(1))[0]
            if not len(ys): continue
            y1=ys.max()+1
            n5,l5,s5,_=cv2.connectedComponentsWithStats(legs[sl].astype(np.uint8),8)
            for k in range(1,n5):
                if s5[k,1]+s5[k,3]>=y1-6: keepl[sl]|=(l5==k)
    legs=keepl
    # Lo que se conserva del ojo: lo oscuro (pupila) y los brillos.
    eye=eye&(((L<30)&(im[...,3]>200))|((L>80)&(ch<14)))
    return beak,legs,eye,lab


def reshape(sheet, legs):
    """Cada pájaro de la hoja, más estrecho y alto, y con las patas estiradas (vistas de pie)."""
    res=np.zeros_like(sheet)
    rows,cols=sheet.shape[0]//CELL, sheet.shape[1]//CELL
    for r in range(rows):
        for c in range(cols):
            cell=sheet[r*CELL:(r+1)*CELL,c*CELL:(c+1)*CELL]
            lg=legs[r*CELL:(r+1)*CELL,c*CELL:(c+1)*CELL]
            a=cell[...,3]>0
            if not a.any(): continue
            ys,xs=np.nonzero(a); y0,y1,x0,x1=ys.min(),ys.max()+1,xs.min(),xs.max()+1
            bird=Image.fromarray(cell[y0:y1,x0:x1]); lgb=lg[y0:y1,x0:x1]
            w,h=bird.size
            # Patas: desde donde empiezan hasta abajo se estiran.
            ly=np.nonzero(lgb.any(1))[0]
            if r in (0, 1, 2, 3) and len(ly) and ly.min()>h*0.6:
                cut=int(ly.min())
                top=bird.crop((0,0,w,cut)); bot=bird.crop((0,cut,w,h))
                bh=int(round((h-cut)*3.2))
                bot=bot.resize((w,bh),Image.LANCZOS)
                nb=Image.new('RGBA',(w,cut+bh)); nb.paste(top,(0,0)); nb.alpha_composite(bot,(0,cut)); bird=nb
            # Más estrecho y alto.
            w2=int(round(bird.width*0.86)); h2=int(round(bird.height*1.12))
            bird=bird.resize((w2,h2),Image.LANCZOS)
            maxh=CELL-8-2
            if bird.height>maxh:
                k=maxh/bird.height; bird=bird.resize((max(1,int(bird.width*k)),maxh),Image.LANCZOS)
            cx=(x0+x1)/2; bottom=y1
            px=int(round(cx-bird.width/2)); py=bottom-bird.height
            canvas=Image.new('RGBA',(CELL,CELL)); canvas.alpha_composite(bird,(max(0,px),max(0,py)))
            res[r*CELL:(r+1)*CELL,c*CELL:(c+1)*CELL]=np.array(canvas)
    return res


def paint(out, lab, mask, rgb, l_base, gain):
    """Pinta [mask] de [rgb] conservando el sombreado: brillo = el de [rgb] + (L - [l_base]) × [gain]."""
    t = cv2.cvtColor(np.array(rgb, np.float32).reshape(1, 1, 3) / 255, cv2.COLOR_RGB2LAB)[0, 0]
    lab2 = lab.copy()
    lab2[..., 0] = np.clip(t[0] + (lab[..., 0] - l_base) * gain, 0, 100)
    lab2[..., 1] = t[1]
    lab2[..., 2] = t[2]
    rgb2 = (np.clip(cv2.cvtColor(lab2, cv2.COLOR_LAB2RGB), 0, 1) * 255).astype(np.uint8)
    out[mask, :3] = rgb2[mask]


def build():
    im = np.array(Image.open(os.path.join(DRAWABLE, 'pet_pescador.png')).convert('RGBA'))
    beak, legs, eye, lab = parts(im)
    # Todo blanco, con poco sombreado (gain) y sin el tono de la base (chroma).
    zones=[
        zone((46,116,174),(236,236,232),gain=0.5,chroma=0.05),
        zone((36,73,117),(214,214,210),gain=0.5,chroma=0.05),
        zone((75,165,216),(246,246,242),gain=0.5,chroma=0.05),
        zone((205,108,52),(240,238,232),gain=0.5,chroma=0.05),
        zone((232,162,104),(248,246,240),gain=0.5,chroma=0.05),
        zone((136,74,46),(206,204,198),gain=0.5,chroma=0.05),
        zone((223,226,219),(250,250,248),gain=0.5,chroma=0.05),
        zone((28,29,40),(190,190,192),gain=0.4,chroma=0.05),
    ]
    out = np.array(recolor(Image.fromarray(im), zones))
    out[eye] = im[eye]
    paint(out, lab, beak, BEAK, 10, 1.6)
    paint(out, lab, legs, LEGS, 55, 0.8)
    return reshape(out, legs)


if __name__ == '__main__':
    Image.fromarray(build()).save(os.path.join(DRAWABLE, 'pet_garza.png'), optimize=True)
    print('garza -> pet_garza.png')
