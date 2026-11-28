#!/usr/bin/env python3
"""Builds a LingoCraft audio pack: every vanilla item and block name of one language, spoken by a Piper voice.

Usage:
  python generate.py --lang lang/de_de.json --english lang/en_us.json --voice voices/de_DE-thorsten-medium.onnx \
      --language de_de --version 1 --out build/audio-packs

Output:
  <out>/lingocraft-audio-<language>-<version>/<translation key>.ogg
  <out>/lingocraft-audio-<language>-<version>/take.<translation key>.ogg   (with --sentences)
  <out>/lingocraft-audio-<language>-<version>/pack.json
  <out>/lingocraft-audio-<language>-<version>.zip   (the directory above, for the download)

Needs piper-tts (pip install piper-tts) and ffmpeg with libvorbis. Files that exist already are kept, so an
interrupted run continues where it stopped.
"""
import argparse
import hashlib
import json
import os
import re
import subprocess
import sys
import tempfile
import time
import wave
import zipfile

NAME_KEY = re.compile(r'(item|block)\.minecraft\.[a-z0-9_]+')
# trims silence at both ends, so the name starts right away
TRIM = ('silenceremove=start_periods=1:start_threshold=-50dB,areverse,'
        'silenceremove=start_periods=1:start_threshold=-50dB,areverse')


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--lang', required=True, help='Minecraft language file of the spoken language')
    parser.add_argument('--english', required=True, help='en_us.json, defines which keys exist')
    parser.add_argument('--voice', required=True, help='Piper voice (.onnx, with .onnx.json next to it)')
    parser.add_argument('--voice-license', required=True, help='license of the voice, e.g. CC0')
    parser.add_argument('--attribution', default='', help='credit line the voice license requires, stored in pack.json')
    parser.add_argument('--language', required=True, help='Minecraft language code, e.g. de_de')
    parser.add_argument('--version', required=True)
    parser.add_argument('--out', required=True)
    parser.add_argument('--length-scale', type=float, default=1.0,
                        help='speaking speed, above 1 is slower; learners need slower names than the default')
    parser.add_argument('--limit', type=int, default=0, help='only the first N names, for tests')
    parser.add_argument('--sentences', help='TSV from ./gradlew :core:exportSentences: key, "take" sentence; '
                                              'spoken into take.<key>.ogg')
    args = parser.parse_args()

    from piper import PiperVoice, SynthesisConfig  # imported late so --help works without piper

    with open(args.lang, encoding='utf-8') as f:
        lang = json.load(f)
    with open(args.english, encoding='utf-8') as f:
        english = json.load(f)
    keys = [k for k in english if NAME_KEY.fullmatch(k) and k in lang and '%' not in lang[k]]
    if args.limit:
        keys = keys[:args.limit]
    texts = {key: (key, lang[key]) for key in keys}
    sentences = 0
    if args.sentences:
        with open(args.sentences, encoding='utf-8') as f:
            for line in f:
                key, sentence = line.rstrip('\n').split('\t')
                if key in texts:
                    texts['take.' + key] = ('take.' + key, sentence)
                    sentences += 1

    pack_id = f'lingocraft-audio-{args.language}-{args.version}'
    pack_dir = os.path.join(args.out, pack_id)
    os.makedirs(pack_dir, exist_ok=True)
    voice = PiperVoice.load(args.voice)

    start = time.time()
    with tempfile.TemporaryDirectory() as tmp:
        for index, (file, text) in enumerate(texts.values()):
            target = os.path.join(pack_dir, file + '.ogg')
            if os.path.exists(target):
                continue
            wav = os.path.join(tmp, 'name.wav')
            with wave.open(wav, 'wb') as w:
                voice.synthesize_wav(text, w, syn_config=SynthesisConfig(length_scale=args.length_scale))
            subprocess.run(['ffmpeg', '-nostdin', '-loglevel', 'error', '-y', '-i', wav, '-af', TRIM,
                            '-ac', '1', '-c:a', 'libvorbis', '-q:a', '3', target + '.part.ogg'], check=True)
            os.replace(target + '.part.ogg', target)
            if index % 100 == 0:
                print(f'{args.language}: {index}/{len(texts)} after {time.time() - start:.0f}s', flush=True)

    with open(os.path.join(pack_dir, 'pack.json'), 'w', encoding='utf-8') as f:
        json.dump({
            'format': 1,
            'language': args.language,
            'version': args.version,
            'voice': os.path.basename(args.voice).removesuffix('.onnx'),
            'voice_license': args.voice_license,
            'length_scale': args.length_scale,
            'attribution': args.attribution,
            'names': len(keys),
            'sentences': sentences,
        }, f, indent=2)

    archive = os.path.join(args.out, pack_id + '.zip')
    with zipfile.ZipFile(archive, 'w', zipfile.ZIP_STORED) as z:  # ogg is compressed already
        for name in sorted(os.listdir(pack_dir)):
            z.write(os.path.join(pack_dir, name), f'{pack_id}/{name}')
    with open(archive, 'rb') as f:
        digest = hashlib.sha256(f.read()).hexdigest()
    print(json.dumps({'id': pack_id, 'sha256': digest, 'size': os.path.getsize(archive), 'names': len(keys),
                      'sentences': sentences,
                      'seconds': round(time.time() - start)}))


if __name__ == '__main__':
    sys.exit(main())
