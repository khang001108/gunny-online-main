import io,urllib.request,zipfile,sys,json
class Remote(io.RawIOBase):
 def __init__(self,url,size):self.url=url;self.size=size;self.at=0
 def seekable(self):return True
 def tell(self):return self.at
 def seek(self,n,w=0):self.at=n+(self.at if w==1 else self.size if w==2 else 0);return self.at
 def read(self,n=-1):
  n=min(n if n>=0 else self.size-self.at,self.size-self.at)
  if not n:return b''
  req=urllib.request.Request(self.url+'?at='+str(self.at),headers={'Range':f'bytes={self.at}-{self.at+n-1}'})
  with urllib.request.urlopen(req,timeout=40) as r:
   if r.status!=206:raise ValueError('Range unavailable: '+str(r.status))
   b=r.read(n+1)
  if len(b)!=n:raise ValueError('Wrong range')
  self.at+=n;return b
if __name__=='__main__':
 with zipfile.ZipFile(Remote(sys.argv[1],int(sys.argv[2]))) as z:
  files=[{'name':i.filename,'size':i.file_size,'compressed':i.compress_size,'type':i.compress_type,'offset':i.header_offset} for i in z.infolist()]
  print(json.dumps(files,indent=2))
