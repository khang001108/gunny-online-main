"""Wrap the shipped small PNG icon losslessly in Symbian SVG Tiny primitives.

SVG Tiny/MIF cannot rely on external raster files or browser data-URI support.
Horizontal runs retain original RGBA pixels without inventing/redrawing artwork.
"""
from pathlib import Path
from PIL import Image

from build_cache import write_text

def build(source:Path,destination:Path):
    image=Image.open(source).convert('RGBA');w,h=image.size
    if not (1<=w<=256 and 1<=h<=256):raise ValueError('Unexpected handset icon dimensions')
    lines=['<?xml version="1.0" encoding="UTF-8"?>',f'<svg xmlns="http://www.w3.org/2000/svg" version="1.1" baseProfile="tiny" width="{w}" height="{h}" viewBox="0 0 {w} {h}">']
    for y in range(h):
        x=0
        while x<w:
            rgba=image.getpixel((x,y));end=x+1
            while end<w and image.getpixel((end,y))==rgba:end+=1
            if rgba[3]:
                r,g,b,a=rgba;opacity='' if a==255 else f' fill-opacity="{a/255:.8f}"'
                lines.append(f'<rect x="{x}" y="{y}" width="{end-x}" height="1" fill="#{r:02x}{g:02x}{b:02x}"{opacity}/>')
            x=end
    lines.append('</svg>');write_text(destination,'\n'.join(lines)+'\n',encoding='ascii')
    return w,h
