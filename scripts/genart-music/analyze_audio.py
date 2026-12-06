# Compare audio tracks: onsets, tempo, band energy, pitch variety, stereo width.
# Usage: uv run --project scripts/genart-music --with librosa python scripts/genart-music/analyze_audio.py <file.m4a> [...]
import sys, subprocess, numpy as np, librosa
def load(p):
    raw = subprocess.run(['ffmpeg','-v','error','-i',p,'-map','0:a:0','-ac','2','-ar','32000','-f','f32le','-'],capture_output=True,check=True).stdout
    return np.frombuffer(raw,dtype=np.float32).reshape(-1,2).T, 32000
for p in sys.argv[1:]:
    st, sr = load(p); y = st.mean(0)
    print('==', p.split('/')[-1], f'{len(y)/sr:.0f}s')
    on = librosa.onset.onset_detect(y=y, sr=sr, units='time')
    tempo = librosa.beat.beat_track(y=y, sr=sr)[0]
    S = np.abs(librosa.stft(y, n_fft=4096))
    f = librosa.fft_frequencies(sr=sr, n_fft=4096)
    e = (S**2).mean(1); tot = e.sum()
    bands = [(20,80),(80,250),(250,1000),(1000,4000),(4000,16000)]
    print(' onsets/s %.2f  tempo %.0f' % (len(on)/(len(y)/sr), float(np.atleast_1d(tempo)[0])))
    print(' bands% ' + ' '.join('%d-%d:%.1f' % (a,b,100*e[(f>=a)&(f<b)].sum()/tot) for a,b in bands))
    print(' centroid %.0f Hz  flatness %.4f' % (librosa.feature.spectral_centroid(S=S,sr=sr).mean(), librosa.feature.spectral_flatness(S=S).mean()))
    rms = librosa.feature.rms(y=y, frame_length=4096, hop_length=2048)[0]
    print(' rms dB mean %.1f  dyn range (p95-p5) %.1f dB' % (20*np.log10(rms.mean()+1e-9), 20*np.log10(np.percentile(rms,95)/(np.percentile(rms,5)+1e-9))))
    ch = librosa.feature.chroma_cqt(y=librosa.effects.harmonic(y), sr=sr)
    cm = ch.mean(1); cm/=cm.sum()
    names='C C# D D# E F F# G G# A A# B'.split()
    print(' chroma top: ' + ' '.join('%s:%.2f'%(names[i],cm[i]) for i in np.argsort(-cm)[:6]))
    # pitch-class changes per second (dominant chroma changes)
    dom = ch.argmax(0); chg = (np.diff(dom)!=0).sum()/(len(y)/sr)
    ent = -(cm*np.log2(cm+1e-9)).sum()
    print(' dominant-pitch changes/s %.2f  chroma entropy %.2f/3.58' % (chg, ent))
    h,pc = librosa.effects.hpss(y)
    print(' percussive/harmonic energy %.3f' % ((pc**2).sum()/(h**2).sum()))
    mid=(st[0]+st[1])/2; side=(st[0]-st[1])/2
    print(' stereo side/mid %.3f' % ((side**2).sum()/((mid**2).sum()+1e-9)))
    # sections: per-30s onset rate + centroid
    for i in range(0, int(len(y)/sr), 30):
        seg=y[i*sr:(i+30)*sr]
        if len(seg)<sr*10: break
        o=librosa.onset.onset_detect(y=seg,sr=sr)
        print('  [%3d-%3ds] onsets/s %.2f centroid %.0f rms %.1fdB' % (i,i+30,len(o)/(len(seg)/sr), librosa.feature.spectral_centroid(y=seg,sr=sr).mean(), 20*np.log10(np.sqrt((seg**2).mean())+1e-9)))
