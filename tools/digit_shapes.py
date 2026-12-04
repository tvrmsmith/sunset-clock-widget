import math, numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter

CW=0.56  # cell width in digit-height units (height = 1.0)

def arc(cx,cy,rx,ry,a0,a1,n=48):
    return [(cx+rx*math.cos(math.radians(a0+(a1-a0)*i/n)), cy+ry*math.sin(math.radians(a0+(a1-a0)*i/n))) for i in range(n+1)]
def bez(p0,p1,p2,p3,n=40):
    out=[]
    for i in range(n+1):
        t=i/n;u=1-t
        out.append((u**3*p0[0]+3*u*u*t*p1[0]+3*u*t*t*p2[0]+t**3*p3[0], u**3*p0[1]+3*u*u*t*p1[1]+3*u*t*t*p2[1]+t**3*p3[1]))
    return out

def six():
    stem=arc(0.38,0.68,0.36,0.66,180,271)
    bowl=arc(0.28,0.70,0.26,0.30,180,180+360)   # full loop starting at left
    return [stem, bowl]
def rot180(strokes): return [[(CW-x,1-y) for x,y in s] for s in strokes]

def nine_diag(phi=35, cy=0.30, rx=0.27, ry=0.30, cx=0.28):
    # round bowl; the tail leaves it tangentially and runs straight down-left to the baseline
    p=math.radians(phi)
    px,py=cx+rx*math.cos(p), cy+ry*math.sin(p)
    dx,dy=-rx*math.sin(p), ry*math.cos(p)
    t=(1.0-py)/dy
    return [arc(cx,cy,rx,ry,phi,phi+360),[(px,py),(px+dx*t,1.0)]]

G={}
G['0']=[arc(0.28,0.28,0.28,0.28,180,360)+arc(0.28,0.72,0.28,0.28,0,180)+[(0.0,0.28)]]
G['1']=[[(0.16,0.20),(0.40,0.0),(0.40,1.0)]]
G['2']=[arc(0.28,0.27,0.27,0.27,180,395)+[(0.02,1.0),(0.56,1.0)]]
# Both curves end at the same middle point (0.27, 0.50) heading left, with a short bar to the left.
G['3']=[arc(0.27,0.25,0.25,0.25,200,450), arc(0.27,0.75,0.27,0.25,150,-90), [(0.15,0.50),(0.27,0.50)]]
G['4']=[[(0.41,1.0),(0.41,0.0),(0.0,0.68),(0.56,0.68)]]
G['5']=[[(0.50,0.0),(0.08,0.0),(0.05,0.44)]+arc(0.28,0.70,0.28,0.30,238,238+300-10)[0:]]
G['6']=rot180(nine_diag())
G['7']=[[(0.02,0.0),(0.54,0.0),(0.20,1.0)]]
G['8']=[arc(0.28,0.245,0.235,0.245,90,450), arc(0.28,0.745,0.26,0.255,-90,270)]
G['9']=nine_diag()

SS=4
def draw_text(text, size, stroke, gap, W, H, tracking=0.12):
    """returns L mask (W,H) of the digits as round-capped strokes + (top,bottom) of digit band"""
    m=Image.new('L',(W*SS,H*SS),0); d=ImageDraw.Draw(m)
    sp=size*(CW+tracking)
    seq=[c for c in text]
    widths=[(sp if c!=' ' else gap*size) for c in seq]
    total=sum(widths)-size*tracking
    x=(W-total)/2; y0=(H-size)/2
    sw=stroke*size
    # inset so strokes stay in cell: shift by half stroke
    for c,wd in zip(seq,widths):
        if c!=' ':
            for s in G[c]:
                pts=[((x+px*size)*SS,(y0+py*size)*SS) for px,py in s]
                r=sw*SS/2
                # stamp round dots densely along the path: clean round caps and joins, no notches
                for (x0_,y0_),(x1_,y1_) in zip(pts[:-1],pts[1:]):
                    n=max(1,int(math.hypot(x1_-x0_,y1_-y0_)/(r*0.25)))
                    for k in range(n+1):
                        t=k/n; px=x0_+(x1_-x0_)*t; py=y0_+(y1_-y0_)*t
                        d.ellipse([px-r,py-r,px+r,py+r],fill=255)
        x+=wd
    return m.resize((W,H),Image.LANCZOS), y0-sw/2, y0+size+sw/2

def bg(W,H):
    px=np.zeros((H,W,3),dtype=np.uint8)
    top=np.array([0x0F,0x0B,0x25]);bot=np.array([0x2A,0x14,0x40])
    for y in range(H): px[y,:]=top+(bot-top)*y/H
    return Image.fromarray(px).convert('RGBA')

STOPS=[(0,(255,194,71)),(0.52,(255,106,26)),(1,(255,46,126))]
def col(t):
    for (a,ca),(b,cb) in zip(STOPS,STOPS[1:]):
        if t<=b:
            u=(t-a)/(b-a); return [ca[i]+(cb[i]-ca[i])*u for i in range(3)]
    return STOPS[-1][1]

def panel(text,label,size=330,stroke=0.075,gap=0.40,W=1080,H=520):
    mask,top,bot=draw_text(text,size,stroke,gap,W,H)
    g=np.zeros((H,W,3),dtype=np.uint8)
    for y in range(H):
        t=min(max((y-top)/(bot-top),0),1); g[y,:]=col(t)
    fg=Image.fromarray(g).convert('RGBA'); fg.putalpha(mask)
    glow=Image.new('RGBA',(W,H),(255,46,126,255)); glow.putalpha(mask.filter(ImageFilter.GaussianBlur(16)).point(lambda v:int(v*0.6)))
    im=Image.alpha_composite(bg(W,H),glow); im=Image.alpha_composite(im,fg).convert('RGB')
    ImageDraw.Draw(im).text((24,16),label,fill=(255,217,194),font=ImageFont.truetype('Outfit.ttf',30))
    return im

if __name__=='__main__':
    ims=[]
    for stroke,name in ((0.060,'thin 0.060'),(0.080,'medium 0.080'),(0.100,'bold 0.100')):
        ims.append(panel("06 11",f"Hand-drawn digits, stroke {name}",stroke=stroke))
        ims.append(panel("29 47",f"Hand-drawn digits, stroke {name}",stroke=stroke))
    out=Image.new('RGB',(2160,520*3))
    for i,im in enumerate(ims): out.paste(im,((i%2)*1080,(i//2)*520))
    out.save('digits_compare.png')
    sheet=panel("01234",'All digits',size=300,stroke=0.08,W=1080,H=460)
    sheet2=panel("56789",'All digits',size=300,stroke=0.08,W=1080,H=460)
    s=Image.new('RGB',(1080,920)); s.paste(sheet,(0,0)); s.paste(sheet2,(0,460)); s.save('digits_sheet.png')
