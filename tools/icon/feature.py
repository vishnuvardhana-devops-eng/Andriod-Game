from PIL import Image, ImageDraw, ImageFont, ImageFilter
import math, sys
W,H=1024,500
img=Image.new("RGBA",(W,H))
# Royal purple radial background.
bg=Image.new("RGBA",(W,H)); px=bg.load()
cx,cy=300,250
for y in range(H):
    for x in range(W):
        d=min(1,math.hypot(x-cx,y-cy)/820)
        r=int(84*(1-d)+14*d); g=int(40*(1-d)+8*d); b=int(170*(1-d)+52*d)
        px[x,y]=(r,g,b,255)
img.alpha_composite(bg)
# Sun rays.
rays=Image.new("RGBA",(W,H)); dr=ImageDraw.Draw(rays)
for i in range(18):
    a0=2*math.pi*i/18; a1=a0+math.pi/18
    dr.polygon([(cx,cy),(cx+1400*math.cos(a0),cy+1400*math.sin(a0)),(cx+1400*math.cos(a1),cy+1400*math.sin(a1))],fill=(255,220,120,22))
img.alpha_composite(rays)
# Icon with glow.
icon=Image.open(sys.argv[1]).convert("RGBA").resize((330,330),Image.LANCZOS)
mask=Image.new("L",icon.size,0); ImageDraw.Draw(mask).rounded_rectangle([0,0,329,329],radius=74,fill=255)
icon.putalpha(mask)
glow=Image.new("RGBA",(W,H)); glow.paste((255,200,60,170),(cx-175,cy-175,cx+175,cy+175),mask.resize((350,350)))
img.alpha_composite(glow.filter(ImageFilter.GaussianBlur(28)))
img.alpha_composite(icon,(cx-165,cy-165))
# Title.
anton="/usr/share/fonts/truetype/google-fonts/ofl/anton/Anton-Regular.ttf"
pop="/usr/share/fonts/truetype/google-fonts/Poppins-Bold.ttf"
def text_grad(txt,font,top,bottom):
    m=Image.new("L",(W,H)); ImageDraw.Draw(m).text((0,0),txt,font=font,fill=255)
    bbox=m.getbbox(); m=m.crop(bbox)
    gr=Image.new("RGBA",m.size)
    for y in range(m.size[1]):
        t=y/max(1,m.size[1]-1)
        c=tuple(int(top[i]*(1-t)+bottom[i]*t) for i in range(3))+(255,)
        ImageDraw.Draw(gr).line([(0,y),(m.size[0],y)],fill=c)
    gr.putalpha(m); return gr
f1=ImageFont.truetype(anton,118)
letters=[("L",(255,122,125),(158,18,23)),("U",(107,224,143),(13,107,44)),("D",(255,230,128),(192,132,0)),("O",(116,186,255),(12,78,154))]
gs=[text_grad(ch,f1,t,b) for ch,t,b in letters]
x=int(745-(sum(g.size[0] for g in gs)+10*3)/2)
for (ch,top,bot),g in zip(letters,gs):
    sh=Image.new("RGBA",g.size,(212,137,10,255)); sh.putalpha(g.getchannel("A"))
    img.alpha_composite(sh,(x,62+7)); img.alpha_composite(g,(x,62)); x+=g.size[0]+10
masti=text_grad("MASTI",ImageFont.truetype(anton,92),(255,246,208),(212,137,10))
# ribbon
rb=Image.new("RGBA",(W,H)); d=ImageDraw.Draw(rb)
rx0,ry0,rx1,ry1=530,205,960,320
d.polygon([(rx0-30,ry0+25),(rx0+20,ry0+25),(rx0+20,ry1+12),(rx0-30,ry1+12),(rx0-8,(ry0+ry1)/2+18)],fill=(122,10,34,255))
d.polygon([(rx1+30,ry0+25),(rx1-20,ry0+25),(rx1-20,ry1+12),(rx1+30,ry1+12),(rx1+8,(ry0+ry1)/2+18)],fill=(122,10,34,255))
d.rounded_rectangle([rx0,ry0,rx1,ry1],radius=16,fill=(200,16,46,255),outline=(255,200,61,255),width=4)
img.alpha_composite(rb)
img.alpha_composite(masti,(int((rx0+rx1)/2-masti.size[0]/2),int((ry0+ry1)/2-masti.size[1]/2)))
# Tagline.
f3=ImageFont.truetype(pop,25)
t="Play with friends • Make your avatar"
tw=ImageDraw.Draw(img).textlength(t,font=f3)
ImageDraw.Draw(img).text(((rx0+rx1)/2-tw/2,370),t,font=f3,fill=(255,255,255,235))
img.convert("RGB").save(sys.argv[2])
