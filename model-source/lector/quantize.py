"""Pesos compactos: un byte por número con una escala por fila; la capa de salida no se guarda (es la tabla de palabras girada).
`compact(model)` deja en el modelo los valores que la app reconstruirá y devuelve el bloque para el contenedor BRQ1.
Uso: quantize.py estado.pt tokenizer.json salida.bin estado_compacto.pt [narrador]"""
import sys,os,json,struct,numpy as np,torch
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
def rows(t):
    a=t.detach().cpu().numpy().astype(np.float32);scale=(np.abs(a).max(axis=1)/np.float32(127)).astype(np.float32);scale[scale==0]=np.float32(1)
    q=np.clip(np.rint(a/scale[:,None]),-127,127).astype(np.int8);back=(scale[:,None]*q.astype(np.float32)).astype(np.float32)
    with torch.no_grad():t.copy_(torch.from_numpy(back))
    return b''.join(struct.pack('>f',float(scale[i]))+q[i].tobytes() for i in range(len(q)))
def plain(*ts):return b''.join(t.detach().cpu().numpy().astype('>f4').tobytes() for t in ts)
def compact(model):
    out=struct.pack('>6i',*model.cfg)+rows(model.embedding)+rows(model.position)
    for b in model.blocks:out+=plain(b.n1w,b.n1b)+rows(b.qkv)+plain(b.qkvb)+rows(b.o)+plain(b.ob,b.n2w,b.n2b)+rows(b.f1)+plain(b.f1b)+rows(b.f2)+plain(b.f2b)
    return out+plain(model.normWeight,model.normBias,model.headBias)
def container(blob,vocab_text,tokenizer_text):
    out=struct.pack('>i',0x42525131)
    for p in [blob,vocab_text.encode('utf-8'),tokenizer_text.encode('utf-8')]:out+=struct.pack('>i',len(p))+p
    return out
if __name__=='__main__':
    import lector_tok as T
    from lector_model import Lector
    state,tokfile,out,outstate=sys.argv[1:5];tok=T.Tokenizer(json.load(open(tokfile))['merges'])
    if len(sys.argv)>5:cfg=dict(d=128,heads=4,layers=6,context=256,ff=512)
    else:
        from train_select import CFG as cfg
    model=Lector(tok.vocab_size,**cfg);model.load_state_dict(torch.load(state,weights_only=True));blob=compact(model)
    open(out,'wb').write(container(blob,'\n'.join(tok.vocab_lines())+'\n',tok.tokenizer_json()));torch.save(model.state_dict(),outstate);print('bytes',os.path.getsize(out))
