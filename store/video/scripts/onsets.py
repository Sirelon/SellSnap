import subprocess, sys, array, math
path, t0, t1 = sys.argv[1], float(sys.argv[2]), float(sys.argv[3]); sr=8000; hop=40  # 5 ms
raw=subprocess.run(['ffmpeg','-v','error','-ss',str(t0),'-to',str(t1),'-i',path,'-ac','1','-af','lowpass=f=120','-ar',str(sr),'-f','s16le','-'],capture_output=True).stdout
a=array.array('h'); a.frombytes(raw)
env=[math.sqrt(sum(x*x for x in a[i:i+hop])/hop) for i in range(0,len(a)-hop,hop)]
mx=max(env)
# onset = rising edge crossing 50% of max, with 200 ms refractory
ons=[]; last=-1e9
for i in range(1,len(env)):
    if env[i]>=0.5*mx and env[i-1]<0.5*mx and (i-last)*hop/sr>0.2:
        ons.append(t0+i*hop/sr); last=i
print(len(ons), ' '.join(f'{o:.3f}' for o in ons[:40]))
d=[b-a for a,b in zip(ons,ons[1:])]; d.sort(); print('median ioi', d[len(d)//2] if d else None)
