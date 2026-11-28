import sys, json, re, time, wave, subprocess, os
from piper import PiperVoice
code, voice, out, limit = sys.argv[1], sys.argv[2], sys.argv[3], int(sys.argv[4])
lang = json.load(open(f'lang/{code}.json'))
keys = [k for k in json.load(open('lang/en_us.json')) if re.fullmatch(r'(item|block)\.minecraft\.[a-z0-9_]+', k) and k in lang][:limit]
v = PiperVoice.load(f'voices/{voice}.onnx')
os.makedirs(out, exist_ok=True)
t = time.time()
for k in keys:
    wavp = f'{out}/{k}.wav'
    with wave.open(wavp, 'wb') as w:
        v.synthesize_wav(lang[k], w)
    subprocess.run(['ffmpeg','-nostdin','-loglevel','error','-y','-i',wavp,'-ac','1','-c:a','libvorbis','-q:a','3',f'{out}/{k}.ogg'], check=True)
print(f'{code}: {len(keys)} Namen in {time.time()-t:.1f}s')
