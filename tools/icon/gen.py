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

def background():
    L = Layer()
    L.add(rect_path(0,0,108,108), "#FFF6E5")
    # Yards.
    yards = [((0,0),RED),((63,0),GREEN),((63,63),YEL),((0,63),BLUE)]
    for (x,y),(a,b) in yards:
        L.add(rect_path(x,y,45,45), lin(x,y,x+45,y+45,a,b))
        # Inner white yard pad with a pawn spot, peeking into the visible area.
        ix = x+22 if x==0 else x+5; iy = y+22 if y==0 else y+5
        L.add(rrect_path(ix,iy,18,18,4), "#FFFFFF", 0.92)
        L.add(circle_path(ix+9,iy+9,4.2), lin(ix,iy,ix+18,iy+18,a,b))
    # Home columns (coloured middle lane of each arm).
    L.add(rect_path(18,51,27,6), RED[0]); L.add(rect_path(51,18,6,27), GREEN[0])
    L.add(rect_path(63,51,27,6), YEL[0]); L.add(rect_path(51,63,6,27), BLUE[0])
    # Track cell lines.
    grid="#D9CBB0"
    for v in (45,51,57,63):
        L.add(rect_path(0,v-0.3,45,0.6), grid); L.add(rect_path(63,v-0.3,45,0.6), grid)
        L.add(rect_path(v-0.3,0,0.6,45), grid); L.add(rect_path(v-0.3,63,0.6,45), grid)
    for k in range(0,45,6):
        L.add(rect_path(k-0.3,45,0.6,18), grid); L.add(rect_path(108-k-0.3,45,0.6,18), grid)
        L.add(rect_path(45,k-0.3,18,0.6), grid); L.add(rect_path(45,108-k-0.3,18,0.6), grid)
    # Centre triangles.
    L.add("M45,45 L63,45 L54,54 Z", GREEN[0]); L.add("M63,45 L63,63 L54,54 Z", YEL[0])
    L.add("M63,63 L45,63 L54,54 Z", BLUE[0]); L.add("M45,63 L45,45 L54,54 Z", RED[0])
    # Soft vignette so the foreground pops.
    L.add(rect_path(0,0,108,108), ("rad",54,54,60,[(0,"#00000000"),(0.55,"#00000000"),(1,"#66000000")]))
    return L

def dice(L, cx, cy, s, pips_col="#E8292F"):
    x,y = cx-s/2, cy-s/2
    L.add(rrect_path(x+1.2,y+2.2,s,s,s*0.22), "#000000", 0.28)              # shadow
    L.add(rrect_path(x,y+1.6,s,s,s*0.22), "#C9C2D6")                       # side
    L.add(rrect_path(x,y,s,s,s*0.22), lin(x,y,x+s,y+s,"#FFFFFF","#ECE7F5")) # face
    L.add(rrect_path(x+s*0.08,y+s*0.06,s*0.84,s*0.3,s*0.15), "#FFFFFF", 0.7) # gloss
    r = s*0.085
    for (px,py) in [(0.27,0.25),(0.73,0.25),(0.27,0.5),(0.73,0.5),(0.27,0.75),(0.73,0.75)]:
        L.add(circle_path(x+px*s, y+py*s, r), ("rad", x+px*s-r*0.3, y+py*s-r*0.3, r*1.4, [(0,"#FF6B6B"),(1,"#A30E1A")]))

def crown(L, cx, top, w):
    h = w*0.62; x0 = cx-w/2
    d = (f"M{x0},{top+h} L{x0-w*0.04},{top+h*0.18} L{x0+w*0.27},{top+h*0.5} L{cx},{top} "
         f"L{x0+w*0.73},{top+h*0.5} L{x0+w*1.04},{top+h*0.18} L{x0+w},{top+h} Z")
    L.add(d.replace(f"{top+h}", f"{top+h+0.8}"), "#7A4A00", 0.5)
    L.add(d, lin(cx, top, cx, top+h, "#FFF1A8", "#E09A00"))
    L.add(rrect_path(x0, top+h-w*0.06, w, w*0.16, w*0.05), lin(cx,top+h,cx,top+h+w*0.16,"#FFD54A","#B87800"))
    for (px,c) in [(0,"#E8292F"),(-0.3,"#1C7FE3"),(0.3,"#1EA84B")]:
        L.add(circle_path(cx+px*w, top+h+w*0.02, w*0.05), c)
    for px,py in [(-0.54,0.18),(0,0),(0.54,0.18)]:
        L.add(circle_path(cx+px*w, top+py*h, w*0.055), "#FFF6D0")

def foreground():
    L = Layer()
    # Gold coin "medallion" behind dice for premium feel.
    L.add(circle_path(54,57,24.5), "#000000", 0.25)
    L.add(circle_path(54,56,24), lin(30,32,78,80,"#FFF1A8","#C77B00"))
    L.add(circle_path(54,56,21), ("rad",48,48,26,[(0,"#5B2BD1"),(1,"#1E0E5C")]))
    g = Layer(); dice(g, 54, 58, 22)
    L.group(-12, 54, 58, g)
    crown(L, 54, 26.5, 20)
    return L

def mono():
    L = Layer()
    L.add(circle_path(54,56,22), "#000000")
    crown(L, 54, 26.5, 20)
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
