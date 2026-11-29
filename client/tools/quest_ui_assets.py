"""Pack only the mission UI: native quest.swf skins and the player's chosen dock icon."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter, ImageOps, ImageEnhance, ImageChops
import argparse

def nine(im, width, height, edge=6):
    sw,sh=im.size;b=min(edge,sw//3,sh//3,width//3,height//3);out=Image.new('RGBA',(width,height))
    for x0,x1,dx0,dx1 in [(0,b,0,b),(b,sw-b,b,width-b),(sw-b,sw,width-b,width)]:
        for y0,y1,dy0,dy1 in [(0,b,0,b),(b,sh-b,b,height-b),(sh-b,sh,height-b,height)]:
            out.paste(im.crop((x0,y0,x1,y1)).resize((dx1-dx0,dy1-dy0),Image.Resampling.LANCZOS),(dx0,dy0))
    return out

def pack(native,portraits,icon,client,reference=None):
    def source(folder,id):
        p=next((native/folder).glob(str(id)+'_*.png'));return Image.open(p).convert('RGBA')
    bg=source('quest',133);cat=source('quest',16);activecat=source('quest',17)
    row=source('quest',13);selected=source('quest',14);reward=source('quest',15)
    ok=source('quest',23);new=source('quest',29);claim=source('quest',5)
    if reference:
        new=Image.open(reference).convert('RGBA').crop((732,579,792,638))
        alpha=Image.new('L',new.size);ImageDraw.Draw(alpha).ellipse((3,0,59,58),fill=255);alpha=alpha.filter(ImageFilter.GaussianBlur(.8));new.putalpha(alpha)
    gold=ImageOps.colorize(ImageOps.grayscale(selected),'#94611a','#ffe77c').convert('RGBA');gold.putalpha(selected.getchannel('A'))
    # Keep the native ornament and white lettering while making the central band red.
    mask=Image.new('L',claim.size);ImageDraw.Draw(mask).rounded_rectangle((13,12,166,47),7,fill=255);mask=mask.filter(ImageFilter.GaussianBlur(2))
    tint=claim.copy();px=tint.load();original=claim.load();m=mask.load()
    for y in range(claim.height):
        for x in range(claim.width):
            r,g,b,a=original[x,y];v=m[x,y]/255
            if r>g*1.10 and r>b*1.25 and g<205 and v:
                px[x,y]=(int(r*(1-v)+(min(240,65+r)*v)),int(g*(1-v)+g*.28*v),int(b*(1-v)+b*.55*v),a)
    gray=ImageEnhance.Brightness(ImageOps.grayscale(tint)).enhance(.78).convert('RGBA');gray.putalpha(tint.getchannel('A'))
    chosen=Image.open(icon).convert('RGBA')
    # Trace the object in the supplied enlarged screenshot, excluding its panel/background.
    contour=[(596,401),(676,393),(711,408),(739,431),(771,466),(787,507),(785,548),(759,566),(742,584),(714,611),(713,657),(733,671),(759,693),(776,724),(784,761),(756,774),(731,771),(726,805),(708,838),(687,833),(670,853),(664,890),(636,915),(613,883),(604,866),(583,872),(572,853),(567,805),(570,764),(543,767),(537,813),(534,858),(520,897),(515,941),(491,974),(466,1003),(429,1020),(375,1023),(342,1002),(310,980),(286,957),(271,927),(248,910),(228,865),(224,817),(242,785),(243,758),(263,727),(284,709),(324,690),(367,686),(386,667),(412,644),(443,627),(465,604),(490,582),(525,568),(548,561),(558,532),(572,513),(578,478),(595,441)]
    alpha=Image.new('L',chosen.size);ImageDraw.Draw(alpha).polygon(contour,fill=255);alpha=alpha.filter(ImageFilter.GaussianBlur(2));chosen.putalpha(alpha);chosen=chosen.crop((214,382,798,1032))
    npcpaths=[portraits/'core/images/1_asset.trainer.welcome.npc.png',portraits/'trainer/images/3_asset.trainer.welcome.girl.png',portraits/'core/images/2_asset.trainer.question.npc.png']
    crops=[(0,0,120,122),(29,47,263,266),(9,0,84,74)]
    for scale in (1,2):
        dest=client/f'assets{scale}'
        def save(name,im):im.save(dest/(name+'.png'),optimize=True)
        def atlas(name,images):
            w,h=images[0].size;out=Image.new('RGBA',(w*len(images),h))
            for i,im in enumerate(images):out.paste(im,(i*w,0))
            save(name,out)
        def sized(im,w,h):return im.resize((w*scale,h*scale),Image.Resampling.LANCZOS)
        def skin(im,w,h):return nine(im,w*scale,h*scale,5*scale)
        board=Image.open(dest/'quest-frame.png').convert('RGBA').copy();d=ImageDraw.Draw(board)
        d.rounded_rectangle((4*scale,25*scale,316*scale,236*scale),4*scale,fill='#a07a3d',outline='#4a2b13',width=scale)
        d.rectangle((6*scale,48*scale,121*scale,226*scale),fill='#e6bd62');board.alpha_composite(sized(bg,113,176),(7*scale,49*scale))
        d.rounded_rectangle((123*scale,48*scale,314*scale,226*scale),3*scale,fill='#573716',outline='#e6bd62',width=scale)
        texture=source('frame',193);texture=ImageOps.colorize(ImageOps.grayscale(texture),'#a17e40','#c1a36c').convert('RGBA');texture=texture.resize((30*scale,30*scale),Image.Resampling.LANCZOS)
        for y in range(50*scale,225*scale,texture.height):
            for x in range(125*scale,313*scale,texture.width):board.paste(texture.crop((0,0,min(texture.width,313*scale-x),min(texture.height,225*scale-y))),(x,y))
        save('quest-ui-board',board)
        atlas('quest-ui-cats',[skin(cat,112,19),skin(activecat,112,19)])
        atlas('quest-ui-scopes',[skin(cat,151,19),skin(activecat,151,19)])
        atlas('quest-ui-rows',[skin(row,111,23),skin(gold,111,23)])
        atlas('quest-ui-claim',[sized(gray,179,27),sized(tint,179,27)])
        save('quest-ui-reward',skin(reward,88,23))
        fresh=Image.new('RGBA',(27*scale,20*scale));fresh.alpha_composite(sized(new,20,20),(3*scale,0))
        atlas('quest-ui-marks',[sized(ok,27,20),fresh])
        for size in (16,22,32):
            faces=[]
            for p,crop in zip(npcpaths,crops):
                src=Image.open(p).convert('RGBA').crop(crop);src=ImageOps.fit(src,((size-4)*scale,(size-4)*scale),Image.Resampling.LANCZOS)
                face=Image.new('RGBA',(size*scale,size*scale));fd=ImageDraw.Draw(face);fd.ellipse((0,0,size*scale-1,size*scale-1),fill='#4c2a12');fd.ellipse((scale,scale,(size-1)*scale-1,(size-1)*scale-1),fill='#ffdc76');fd.ellipse((2*scale,2*scale,(size-2)*scale-1,(size-2)*scale-1),fill='#694721')
                m=Image.new('L',src.size);ImageDraw.Draw(m).ellipse((0,0,src.width-1,src.height-1),fill=255);m=ImageChops.multiply(m,src.getchannel('A'));face.paste(src,(2*scale,2*scale),m);faces.append(face)
            atlas('quest-ui-avatars'+str(size),faces)
        base=Image.new('RGBA',(40*scale,40*scale));im=chosen.copy();im.thumbnail((30*scale,33*scale),Image.Resampling.LANCZOS);base.paste(im,((40*scale-im.width)//2,(40*scale-im.height)//2),im)
        frames=[]
        for phase in range(4):
            out=Image.new('RGBA',base.size)
            if phase:
                dil=base.getchannel('A').filter(ImageFilter.MaxFilter(4*scale+1));halo=dil.filter(ImageFilter.GaussianBlur(2.2*scale));halo=halo.point(lambda a:int(a*phase/3*.9));glow=Image.new('RGBA',base.size,'#ffc414');glow.putalpha(halo);out.alpha_composite(glow)
                inner=base.getchannel('A').filter(ImageFilter.MaxFilter(2*scale+1)).filter(ImageFilter.GaussianBlur(.6*scale));inner=inner.point(lambda a:int(a*phase/3));goldglow=Image.new('RGBA',base.size,'#fff727');goldglow.putalpha(inner);out.alpha_composite(goldglow)
            out.alpha_composite(base)
            if phase==3:
                sd=ImageDraw.Draw(out)
                for x,y in [(7,12),(34,24),(13,35)]:sd.line((x*scale,(y-2)*scale,x*scale,(y+2)*scale),fill='white',width=scale);sd.line(((x-2)*scale,y*scale,(x+2)*scale,y*scale),fill='white',width=scale)
            frames.append(out)
        atlas('quest-ui-dock',frames)

if __name__=='__main__':
    p=argparse.ArgumentParser();p.add_argument('--native',type=Path,required=True);p.add_argument('--portraits',type=Path,required=True);p.add_argument('--icon',type=Path,required=True);p.add_argument('--reference',type=Path);p.add_argument('--client',type=Path,default=Path(__file__).resolve().parents[1]);a=p.parse_args();pack(a.native,a.portraits,a.icon,a.client,a.reference)
