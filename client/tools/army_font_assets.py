"""Extract only Army2 bitmap letter shapes. Existing Gunny artwork is never rewritten."""
from pathlib import Path
from io import BytesIO
from PIL import Image, ImageFilter
import argparse, hashlib, json, struct, zipfile

CHARS=" 0123456789+-*='_?.,<>/[]{}!@#$%^&*():aáàảãạâấầẩẫậăắằẳẵặbcdđeéèẻẽẹêếềểễệfghiíìỉĩịjklmnoóòỏõọôốồổỗộơớờởỡợpqrstuúùủũụưứừửữựvxyýỳỷỹỵzwAÁÀẢÃẠĂẰẮẲẴẶÂẤẦẨẪẬBCDĐEÉÈẺẼẸÊẾỀỂỄỆFGHIÍÌỈĨỊJKLMNOÓÒỎÕỌÔỐỒỔỖỘƠỚỜỞỠỢPQRSTUÚÙỦŨỤƯỨỪỬỮỰVXYÝỲỶỸỴZW"
STYLES=[('small','tahoma_7.png',11,13),('bold','tahoma_7b_white.png',11,13),('large','tahoma_8b.png',14,14)]
COLORS={'white':('#ffffff','#11141a'),'ink':('#26242a',None),'yellow':('#ffe46c','#17120c'),'orange':('#bc5f10',None),'green':('#087d32',None),'purple':('#8834a5',None),'red':('#ff281e',None),'body':('#0f1a2c','#ffffff')}

def constant_strings(data):
    pos=10;count=struct.unpack_from('>H',data,8)[0];i=1;result=[]
    while i<count:
        tag=data[pos];pos+=1
        if tag==1:
            n=struct.unpack_from('>H',data,pos)[0];pos+=2;result.append(data[pos:pos+n].decode('utf-8'));pos+=n
        elif tag in (3,4):pos+=4
        elif tag in (5,6):pos+=8;i+=1
        elif tag in (7,8,16,19,20):pos+=2
        elif tag in (9,10,11,12,17,18):pos+=4
        elif tag==15:pos+=3
        else:raise ValueError('Unknown class constant '+str(tag))
        i+=1
    return result

def build(exe,seed,client):
    with zipfile.ZipFile(exe) as army,zipfile.ZipFile(seed) as gunny:
        # The PC class has CP1252-misdecoded UTF-8. Verify the repaired Vietnamese
        # order byte-for-byte; never use its replacement characters as a glyph map.
        encoded=next(s for s in constant_strings(army.read('CLib/mFont.class')) if s.startswith(' 0123456789'))
        assert CHARS.encode('utf-8').decode('cp1252',errors='replace')==encoded
        data=gunny.read('font.dat');count=struct.unpack_from('>H',data)[0]
        chars=[chr(struct.unpack_from('>H',data,2+i*3)[0]) for i in range(count)]
        fallback=Image.open(BytesIO(gunny.read('font.png'))).convert('RGBA')
        fallback_small=Image.open(BytesIO(gunny.read('font-pc.png'))).convert('RGBA')
        masks=[];advances=[];origins={}
        for style,name,height,width in STYLES:
            source_bytes=army.read('res/font/fontT/'+name);origins[name]=hashlib.sha256(source_bytes).hexdigest()
            src=Image.open(BytesIO(source_bytes)).convert('RGBA')
            assert src.height==1+(len(CHARS)-1)*height
            glyphs=[];widths=[]
            for i,ch in enumerate(chars):
                if ch==' ':
                    mask=Image.new('L',(width,height));advance=5 if style=='large' else 4
                elif ch in CHARS:
                    index=CHARS.index(ch);crop=src.crop((0,1+(index-1)*height,src.width,1+index*height))
                    mask=Image.new('L',(width,height));mask.paste(crop.getchannel('A'),(1,0));box=crop.getbbox();advance=(box[2]+1) if box else 4
                else:
                    # Preserve Gunny's extra punctuation/arrows; never invent a Vietnamese letter.
                    fw,fh=(11,14) if style=='large' else (8,10)
                    old=fallback if style=='large' else fallback_small
                    crop=old.crop((i%16*fw,i//16*fh,i%16*fw+fw,i//16*fh+fh))
                    mask=Image.new('L',(width,height));mask.paste(crop.getchannel('A').point(lambda a:255 if a>=100 else 0),(1,0))
                    original=data[2+i*3+2];advance=original if style=='large' else (original*8+5)//11
                assert 0<advance<=width
                glyphs.append(mask);widths.append(advance)
            masks.append(glyphs);advances.append(widths)
        metadata=struct.pack('>IH',0x41463234,count)+b''.join(struct.pack('>HBBB',ord(ch),advances[0][i],advances[1][i],advances[2][i]) for i,ch in enumerate(chars))
        for scale in (1,2):
            dest=client/('assets'+str(scale));(dest/'army-font.dat').write_bytes(metadata)
            for style_index,(style,name,height,width) in enumerate(STYLES):
                for color,(ink,outline) in COLORS.items():
                    if style=='small' and color=='body' or style=='bold' and color not in ('green','ink') or style=='large' and color!='body':continue
                    atlas=Image.new('RGBA',(width*16,height*((count+15)//16)))
                    for i,mask in enumerate(masks[style_index]):
                        tile=Image.new('RGBA',mask.size)
                        if outline:
                            edge=mask.filter(ImageFilter.MaxFilter(3));halo=Image.new('RGBA',mask.size,outline);halo.putalpha(edge);tile.alpha_composite(halo)
                        glyph=Image.new('RGBA',mask.size,ink);glyph.putalpha(mask);tile.alpha_composite(glyph)
                        atlas.alpha_composite(tile,(i%16*width,i//16*height))
                    atlas.resize((atlas.width*scale,atlas.height*scale),Image.Resampling.NEAREST).save(dest/('army-'+style+'-'+color+'.png'),optimize=True)
        return {'source':str(exe),'source_sha256':hashlib.sha256(exe.read_bytes()).hexdigest(),'glyph_count':count,'native_glyph_count':len(CHARS),'native_images':origins,'fallback_symbols':[ch for ch in chars if ch not in CHARS]}

if __name__=='__main__':
    p=argparse.ArgumentParser();p.add_argument('--source',type=Path,required=True);p.add_argument('--seed',type=Path,required=True)
    args=p.parse_args();client=Path(__file__).resolve().parents[1]
    result=build(args.source,args.seed,client)
    output=client/'build/army-font-review';output.mkdir(parents=True,exist_ok=True);(output/'provenance.json').write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding='utf-8')
    print('Packed Army2 native Vietnamese bitmap fonts for E72/E6; Asha inherits E72 fonts. No existing artwork changed.')
