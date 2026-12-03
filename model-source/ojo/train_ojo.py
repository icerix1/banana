"""Entrena Ojo 2 (Ojo 1 era la misma red con 8/16/32 canales y 96 unidades): red convolucional propia (inicio aleatorio) que reconoce un carácter de código mirando su celda y las dos vecinas (48×24).
Uso: train_ojo.py carpeta_de_tipografias carpeta_con_fuentes_java salida/ minutos [hilos]"""
import sys,os,time,json,struct,random,glob,numpy as np,torch,torch.nn as nn,torch.nn.functional as F,multiprocessing as mp
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
import ojo_data as D
class Ojo(nn.Module):
    def __init__(self,classes,a=12,b=24,c=48,hidden=128):
        super().__init__();self.dims=(a,b,c,hidden);self.c1=nn.Conv2d(1,a,3,padding=1);self.c2=nn.Conv2d(a,b,3,padding=1);self.c3=nn.Conv2d(b,c,3,padding=1);self.f1=nn.Linear(c*3*6,hidden);self.f2=nn.Linear(hidden,classes)
    def forward(self,x):
        x=F.max_pool2d(F.relu(self.c1(x)),2);x=F.max_pool2d(F.relu(self.c2(x)),2);x=F.max_pool2d(F.relu(self.c3(x)),2);return self.f2(F.relu(self.f1(x.flatten(1))))
def weights(m):
    out=struct.pack('>8i',0x424F4A32,len(D.CHARS),D.W,D.H,*m.dims)+D.CHARS.encode('utf-8').ljust(256,b'\0')
    for t in (m.c1.weight,m.c1.bias,m.c2.weight,m.c2.bias,m.c3.weight,m.c3.bias,m.f1.weight,m.f1.bias,m.f2.weight,m.f2.bias):out+=t.detach().numpy().astype('>f4').tobytes()
    return out
def job(a):return D.samples(*a)
if __name__=='__main__':
    fontdir,srcdir,out,minutes=sys.argv[1],sys.argv[2],sys.argv[3],float(sys.argv[4]);os.makedirs(out,exist_ok=True);torch.set_num_threads(int(sys.argv[5]) if len(sys.argv)>5 else 3)
    corpus=[l.rstrip('\n').replace('\t','    ') for f in sorted(glob.glob(os.path.join(srcdir,'*.java'))) for l in open(f,encoding='utf-8',errors='ignore') if l.strip() and not l.lstrip().startswith(('*','/*'))];allf=D.fonts(fontdir);train=[f for f in allf if not any(h in f for h in D.HELD)];held=[f for f in allf if any(h in f for h in D.HELD)];print('fonts',len(train),'held',[os.path.basename(h) for h in held],'corpus',len(corpus),flush=True)
    pool=mp.Pool(3);hx,hy=D.samples(999,held,corpus,500);sx,sy=D.samples(998,train,corpus,400);hx=torch.tensor(hx)[:,None];hy=torch.tensor(hy);sx=torch.tensor(sx)[:,None];sy=torch.tensor(sy)
    torch.manual_seed(1);m=Ojo(len(D.CHARS));opt=torch.optim.AdamW(m.parameters(),lr=2e-3,weight_decay=1e-4);print('params',sum(p.numel() for p in m.parameters()),flush=True);start=time.time();budget=minutes*60;rnd=0;log=open(os.path.join(out,'training-log.txt'),'a');seen=0
    def acc(x,y):
        m.eval()
        with torch.no_grad():p=torch.cat([m(x[i:i+4096]).argmax(1) for i in range(0,len(x),4096)])
        m.train();return (p==y).float().mean().item(),p
    while time.time()-start<budget:
        parts=pool.map(job,[(rnd*10+k,train,corpus,700) for k in range(3)]);rnd+=1;X=torch.tensor(np.concatenate([p[0] for p in parts]))[:,None];Y=torch.tensor(np.concatenate([p[1] for p in parts]));el=time.time()-start;lr=2e-3*(0.03+0.97*0.5*(1+np.cos(np.pi*min(1,el/budget))))
        for g in opt.param_groups:g['lr']=lr
        for ep in range(2):
            perm=torch.randperm(len(X))
            for i in range(0,len(X),256):
                idx=perm[i:i+256];loss=F.cross_entropy(m(X[idx]),Y[idx],label_smoothing=.03);opt.zero_grad();loss.backward();opt.step()
        seen+=len(X)
        if rnd%4==0:
            a1,_=acc(sx,sy);a2,_=acc(hx,hy);line=f'round {rnd} min {el/60:.1f} glyphs {seen} loss {loss.item():.3f} seen-fonts {a1:.4f} held-fonts {a2:.4f}';print(line,flush=True);log.write(line+'\n');log.flush();open(os.path.join(out,'ojo2.bin'),'wb').write(weights(m));torch.save(m.state_dict(),os.path.join(out,'state.pt'))
    a1,_=acc(sx,sy);a2,p=acc(hx,hy);wrong={}
    for t,q in zip(hy.tolist(),p.tolist()):
        if t!=q:wrong[D.CHARS[t]+'→'+D.CHARS[q]]=wrong.get(D.CHARS[t]+'→'+D.CHARS[q],0)+1
    top=sorted(wrong.items(),key=lambda kv:-kv[1])[:25];line=f'FINAL glyphs {seen} seen-fonts {a1:.4f} held-fonts {a2:.4f} confusions {top}';print(line,flush=True);log.write(line+'\n');open(os.path.join(out,'ojo2.bin'),'wb').write(weights(m));torch.save(m.state_dict(),os.path.join(out,'state.pt'))
    with torch.no_grad():lg=m(hx[:64])
    json.dump({'cells':[[int(round(v*255)) for v in hx[i,0].flatten().tolist()] for i in range(64)],'labels':lg.argmax(1).tolist(),'note':'celdas cuantizadas a 0..255; la app debe elegir la misma clase'},open(os.path.join(out,'parity.json'),'w'))
    json.dump({'name':'Banana Ojo 2','external_weights':False,'initialization':'random','parameters':sum(p.numel() for p in m.parameters()),'classes':len(D.CHARS),'cell':[D.W,D.H],'training':'texto renderizado con tipografías monoespaciadas abiertas (Google Fonts, DejaVu, Liberation, FreeFont, JetBrains Mono) sobre líneas del propio código de Banana y cadenas al azar; ninguna imagen ajena','training_fonts':[os.path.basename(f) for f in train],'held_out_fonts':[os.path.basename(f) for f in held],'glyphs_seen':seen,'accuracy_seen_fonts':a1,'accuracy_held_out_fonts':a2,'top_confusions_held_out':top},open(os.path.join(out,'model-card.json'),'w'),ensure_ascii=False,indent=1)
