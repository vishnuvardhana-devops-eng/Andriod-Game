# Generates the Ludo Masti adaptive icon as Android VectorDrawables + an SVG preview, from one spec.
import math, sys

def circle_path(cx, cy, r):
    return f"M{cx-r},{cy} a{r},{r} 0 1,0 {2*r},0 a{r},{r} 0 1,0 {-2*r},0 Z"

def rrect_path(x, y, w, h, r):
    return (f"M{x+r},{y} H{x+w-r} A{r},{r} 0 0 1 {x+w},{y+r} V{y+h-r} A{r},{r} 0 0 1 {x+w-r},{y+h} "
            f"H{x+r} A{r},{r} 0 0 1 {x},{y+h-r} V{y+r} A{r},{r} 0 0 1 {x+r},{y} Z")

def rect_path(x, y, w, h):
    return f"M{x},{y} H{x+w} V{y+h} H{x} Z"

class Layer:
    def __init__(self): self.items = []; self.gid = 0
    def add(self, d, fill, alpha=1.0): self.items.append(("p", d, fill, alpha))
    def group(self, rot, px, py, layer): self.items.append(("g", rot, px, py, layer))

# fill: "#RRGGBB" or ("lin", x1,y1,x2,y2, [(offset,color)...]) or ("rad", cx,cy,r, stops)

RED=("#FF5A5F","#C8102E"); GREEN=("#3BD67F","#0E8A45"); YEL=("#FFD54A","#E0A100"); BLUE=("#4FA3FF","#1453C4")

def lin(x1,y1,x2,y2,a,b): return ("lin",x1,y1,x2,y2,[(0,a),(1,b)])

def ellipse_path(cx, cy, rx, ry):
    return f"M{cx-rx},{cy} a{rx},{ry} 0 1,0 {2*rx},0 a{rx},{ry} 0 1,0 {-2*rx},0 Z"

def ring_segment(cx, cy, r0, r1, a0, a1):
    """Filled annulus segment between angles a0..a1 (degrees, clockwise from 3 o'clock)."""
    def pt(r, a):
        t = math.radians(a); return (round(cx + r*math.cos(t), 3), round(cy + r*math.sin(t), 3))
    large = 1 if (a1 - a0) % 360 > 180 else 0
    (x0, y0), (x1, y1) = pt(r1, a0), pt(r1, a1)
    (x2, y2), (x3, y3) = pt(r0, a1), pt(r0, a0)
    return (f"M{x0},{y0} A{r1},{r1} 0 {large} 1 {x1},{y1} L{x2},{y2} A{r0},{r0} 0 {large} 0 {x3},{y3} Z")

def star4(cx, cy, r):
    k = r * 0.28
    return (f"M{cx},{cy-r} Q{cx+k*0.35},{cy-k*0.35} {cx+r},{cy} Q{cx+k*0.35},{cy+k*0.35} {cx},{cy+r} "
            f"Q{cx-k*0.35},{cy+k*0.35} {cx-r},{cy} Q{cx-k*0.35},{cy-k*0.35} {cx},{cy-r} Z")

def heart(cx, cy, r):
    return (f"M{cx},{cy+r*0.9} C{cx-r*1.6},{cy-r*0.1} {cx-r*0.9},{cy-r*1.3} {cx},{cy-r*0.45} "
            f"C{cx+r*0.9},{cy-r*1.3} {cx+r*1.6},{cy-r*0.1} {cx},{cy+r*0.9} Z")

def background():
    L = Layer()
    # A bright, happy Ludo board: the four home colours in the corners, a white centre.
    quads = [(0,0,"#FF6B6B","#E8293A"), (54,0,"#5EE38A","#1EA84B"), (54,54,"#FFE066","#F5B800"), (0,54,"#5AB0FF","#1C7FE3")]
    for (x,y,a,b) in quads:
        L.add(rect_path(x,y,54,54), ("rad", x+27, y+27, 50, [(0,a),(1,b)]))
    # Soft white path cross, like the board's track.
    L.add(rect_path(44,0,20,108), "#FFFFFF", 0.35)
    L.add(rect_path(0,44,108,20), "#FFFFFF", 0.35)
    # Big glowing centre disc for the mascot.
    L.add(circle_path(54,55,31), "#000000", 0.12)
    L.add(circle_path(54,54,31), ("rad",54,46,34,[(0,"#FFFFFF"),(0.75,"#FFF6E0"),(1,"#FFE3B0")]))
    return L

def dice(L, cx, cy, s):
    x,y = cx-s/2, cy-s/2
    L.add(rrect_path(x+1.6,y+3.2,s,s,s*0.22), "#1A0A40", 0.45)               # shadow
    L.add(rrect_path(x,y+2.4,s,s,s*0.22), lin(x,y,x+s,y+s,"#D6CCEB","#9C8CC4"))  # side
    L.add(rrect_path(x,y,s,s,s*0.22), lin(x,y,x+s,y+s,"#FFFFFF","#EDE6FA"))  # face
    L.add(rrect_path(x+s*0.08,y+s*0.06,s*0.84,s*0.32,s*0.15), "#FFFFFF", 0.75) # gloss
    r = s*0.1
    for (px,py) in [(0.27,0.27),(0.73,0.27),(0.5,0.5),(0.27,0.73),(0.73,0.73)]:
        L.add(circle_path(x+px*s, y+py*s, r), ("rad", x+px*s-r*0.35, y+py*s-r*0.35, r*1.5, [(0,"#FF7A7A"),(1,"#B00E1E")]))

def mascot(L, cx, cy, col=("#FF8A8A","#F0303F","#A30B1E"), face=True):
    """Ludo Masti's mascot: a chubby, smiling red pawn with a crown. cy is the head centre."""
    light, mid, dark = col
    hr = 13.5
    base = cy + 34
    # Ground shadow.
    L.add(ellipse_path(cx, base+0.8, 17, 3.2), "#5A2A00", 0.25)
    # Body (a soft round bell).
    d = (f"M{cx-16},{base-2} C{cx-17},{base-14} {cx-9},{cy+12} {cx-6},{cy+9} L{cx+6},{cy+9} "
         f"C{cx+9},{cy+12} {cx+17},{base-14} {cx+16},{base-2} C{cx+10},{base+2.5} {cx-10},{base+2.5} {cx-16},{base-2} Z")
    L.add(d, ("rad", cx-6, cy+16, 26, [(0,light),(0.55,mid),(1,dark)]))
    L.add(f"M{cx-11},{base-5} C{cx-12},{base-13} {cx-7},{cy+15} {cx-4},{cy+13} C{cx-6},{cy+18} {cx-8},{base-12} {cx-8},{base-5} Z", "#FFFFFF", 0.35)
    # Collar.
    L.add(ellipse_path(cx, cy+10.5, 9, 2.6), lin(cx-9,cy,cx+9,cy,mid,dark))
    # Head.
    L.add(circle_path(cx, cy, hr), ("rad", cx-4, cy-5, hr*1.5, [(0,light),(0.6,mid),(1,dark)]))
    L.add(ellipse_path(cx-6, cy-7, 4.2, 2.4), "#FFFFFF", 0.55)
    if face:
        # Big sparkly eyes.
        for ex in (cx-5, cx+5):
            L.add(ellipse_path(ex, cy+0.5, 3.1, 3.9), "#2A1030")
            L.add(circle_path(ex+1.0, cy-1.0, 1.25), "#FFFFFF")
            L.add(circle_path(ex-1.0, cy+2.0, 0.6), "#FFFFFF", 0.9)
        # Rosy cheeks.
        L.add(ellipse_path(cx-9.2, cy+5, 2.6, 1.6), "#FF9EC4", 0.85)
        L.add(ellipse_path(cx+9.2, cy+5, 2.6, 1.6), "#FF9EC4", 0.85)
        # Happy open smile with a little tongue.
        L.add(f"M{cx-3.6},{cy+5.2} Q{cx},{cy+11} {cx+3.6},{cy+5.2} Z", "#5A0A1A")
        L.add(f"M{cx-1.9},{cy+7.6} Q{cx},{cy+6.2} {cx+1.9},{cy+7.6} Q{cx},{cy+9.6} {cx-1.9},{cy+7.6} Z", "#FF6F91")
    return cy - hr

def dice(L, cx, cy, s):
    x,y = cx-s/2, cy-s/2
    L.add(rrect_path(x+1.2,y+2.6,s,s,s*0.24), "#3A1A00", 0.3)
    L.add(rrect_path(x,y+2,s,s,s*0.24), lin(x,y,x+s,y+s,"#E2DAF0","#B4A6D2"))
    L.add(rrect_path(x,y,s,s,s*0.24), lin(x,y,x+s,y+s,"#FFFFFF","#F1ECFA"))
    L.add(rrect_path(x+s*0.1,y+s*0.07,s*0.8,s*0.3,s*0.15), "#FFFFFF", 0.8)
    r = s*0.1
    for (px,py) in [(0.27,0.27),(0.73,0.27),(0.5,0.5),(0.27,0.73),(0.73,0.73)]:
        L.add(circle_path(x+px*s, y+py*s, r), ("rad", x+px*s-r*0.35, y+py*s-r*0.35, r*1.5, [(0,"#FF7A7A"),(1,"#B00E1E")]))

def crown(L, cx, top, w, tilt_group=None):
    h = w*0.62; x0 = cx-w/2
    d = (f"M{x0},{top+h} L{x0-w*0.04},{top+h*0.18} L{x0+w*0.27},{top+h*0.5} L{cx},{top} "
         f"L{x0+w*0.73},{top+h*0.5} L{x0+w*1.04},{top+h*0.18} L{x0+w},{top+h} Z")
    L.add(d, lin(cx, top, cx, top+h, "#FFF4B8", "#E59A00"))
    L.add(rrect_path(x0, top+h-w*0.06, w, w*0.18, w*0.05), lin(cx,top+h,cx,top+h+w*0.18,"#FFD54A","#B87800"))
    for (px,c) in [(0,"#E8292F"),(-0.3,"#1C7FE3"),(0.3,"#1EA84B")]:
        L.add(circle_path(cx+px*w, top+h+w*0.03, w*0.055), c)
    for px,py in [(-0.54,0.18),(0,0),(0.54,0.18)]:
        L.add(circle_path(cx+px*w, top+py*h, w*0.065), "#FFF6D0")

def foreground():
    L = Layer()
    top = mascot(L, 52, 46)
    c = Layer(); crown(c, 54, top - 7.5, 13)
    L.group(12, 54, top, c)
    # A little dice buddy at the mascot's side.
    g = Layer(); dice(g, 74, 72, 15)
    L.group(14, 74, 72, g)
    # Love and sparkle.
    L.add(heart(77, 34, 4.2), lin(73,30,81,38,"#FF8FB8","#FF2E7A"))
    L.add(heart(31, 62, 2.6), lin(29,60,33,64,"#FF8FB8","#FF2E7A"), 0.9)
    L.add(star4(32, 36, 3.8), "#FFC21A", 1.0)
    L.add(star4(81, 51, 2.4), "#FFC21A", 0.95)
    return L

def mono():
    L = Layer()
    top = mascot(L, 54, 46, ("#000000","#000000","#000000"), face=False)
    crown(L, 54, top - 7.5, 13)
    return L

# ---------- emitters ----------
def vd_fill(fill, alpha, idx):
    if isinstance(fill,str):
        a = f' android:fillAlpha="{alpha}"' if alpha!=1.0 else ""
        return f' android:fillColor="{fill}"{a}', ""
    kind = fill[0]
    stops = fill[-1]
    items = "".join(f'<item android:offset="{o}" android:color="{c if len(c)==7 else "#"+c[7:9]+c[1:7]}"/>' for o,c in stops)
    if kind=="lin":
        _,x1,y1,x2,y2,_s = fill
        g = f'<gradient android:type="linear" android:startX="{x1}" android:startY="{y1}" android:endX="{x2}" android:endY="{y2}">{items}</gradient>'
    else:
        _,cx,cy,r,_s = fill
        g = f'<gradient android:type="radial" android:centerX="{cx}" android:centerY="{cy}" android:gradientRadius="{r}">{items}</gradient>'
    a = f' android:fillAlpha="{alpha}"' if alpha!=1.0 else ""
    return a, f'<aapt:attr name="android:fillColor">{g}</aapt:attr>'

def vd_items(L, ind="    "):
    out=[]
    for it in L.items:
        if it[0]=="p":
            _,d,fill,alpha = it
            attrs, child = vd_fill(fill, alpha, 0)
            if child: out.append(f'{ind}<path android:pathData="{d}"{attrs}>{child}</path>')
            else: out.append(f'{ind}<path android:pathData="{d}"{attrs}/>')
        else:
            _,rot,px,py,sub = it
            out.append(f'{ind}<group android:rotation="{rot}" android:pivotX="{px}" android:pivotY="{py}">')
            out += vd_items(sub, ind+"    ")
            out.append(f'{ind}</group>')
    return out

def to_vd(L):
    body="\n".join(vd_items(L))
    return ('<?xml version="1.0" encoding="utf-8"?>\n<!-- Generated by tools/icon/gen.py. Edit the script, not this file. -->\n'
            '<vector xmlns:android="http://schemas.android.com/apk/res/android" xmlns:aapt="http://schemas.android.com/aapt"\n'
            '    android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">\n'+body+'\n</vector>\n')

def svg_items(L, defs, counter):
    out=[]
    for it in L.items:
        if it[0]=="p":
            _,d,fill,alpha = it
            if isinstance(fill,str): f=fill
            else:
                counter[0]+=1; gid=f"g{counter[0]}"
                stops="".join(f'<stop offset="{o}" stop-color="{c[:7]}" stop-opacity="{int(c[7:9],16)/255 if len(c)==9 else 1}"/>' for o,c in fill[-1])
                if fill[0]=="lin":
                    _,x1,y1,x2,y2,_s=fill
                    defs.append(f'<linearGradient id="{gid}" gradientUnits="userSpaceOnUse" x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}">{stops}</linearGradient>')
                else:
                    _,cx,cy,r,_s=fill
                    defs.append(f'<radialGradient id="{gid}" gradientUnits="userSpaceOnUse" cx="{cx}" cy="{cy}" r="{r}">{stops}</radialGradient>')
                f=f"url(#{gid})"
            out.append(f'<path d="{d}" fill="{f}" fill-opacity="{alpha}"/>')
        else:
            _,rot,px,py,sub=it
            out.append(f'<g transform="rotate({rot} {px} {py})">'+"".join(svg_items(sub,defs,counter))+'</g>')
    return out

def to_svg(layers, viewbox="0 0 108 108", size=512, mask=None):
    defs=[]; c=[0]
    body="".join("".join(svg_items(L,defs,c)) for L in layers)
    clip=""
    if mask=="circle":
        defs.append('<clipPath id="m"><circle cx="54" cy="54" r="36"/></clipPath>'); body=f'<g clip-path="url(#m)">{body}</g>'
    elif mask=="squircle":
        defs.append('<clipPath id="m"><rect x="18" y="18" width="72" height="72" rx="16"/></clipPath>'); body=f'<g clip-path="url(#m)">{body}</g>'
    return f'<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{size}" viewBox="{viewbox}"><defs>{"".join(defs)}</defs>{body}</svg>'

if __name__=="__main__":
    out=sys.argv[1]; res=sys.argv[2]
    bg,fg,mn=background(),foreground(),mono()
    open(f"{res}/ic_launcher_background.xml","w").write(to_vd(bg))
    open(f"{res}/ic_launcher_foreground.xml","w").write(to_vd(fg))
    open(f"{res}/ic_launcher_monochrome.xml","w").write(to_vd(mn))
    open(f"{out}/preview_circle.svg","w").write(to_svg([bg,fg],"18 18 72 72",256,None).replace('<defs>','<defs>',1))
    open(f"{out}/preview_circle.svg","w").write(to_svg([bg,fg],"0 0 108 108",256,"circle"))
    open(f"{out}/preview_squircle.svg","w").write(to_svg([bg,fg],"18 18 72 72",256,"squircle"))
    open(f"{out}/store_512.svg","w").write(to_svg([bg,fg],"18 18 72 72",512,None))
