#!/usr/bin/env bash
# Creates the speech test data for the game tests in .spike/ (ignored by git):
# Piper in .spike/venv, the Spanish and German voices, and the recordings in .spike/tts2/ named like
# tools/spike/phrases.tsv (row number). Vosk models: see .spike/models (download from alphacephei.com/vosk/models).
# Run the game tests afterwards with LINGOCRAFT_SPIKE_DIR=$PWD/.spike ./gradlew :fabric:runClientGameTest
set -euo pipefail
cd "$(dirname "$0")/../.."
S=.spike
mkdir -p $S/voices $S/tts2 $S/raw
[ -x $S/venv/bin/piper ] || { python3 -m venv $S/venv && $S/venv/bin/pip install -q piper-tts; }
B=https://huggingface.co/rhasspy/piper-voices/resolve/main
for v in de/de_DE/thorsten/medium/de_DE-thorsten-medium es/es_ES/davefx/medium/es_ES-davefx-medium \
         en/en_US/ljspeech/medium/en_US-ljspeech-medium fr/fr_FR/siwis/medium/fr_FR-siwis-medium it/it_IT/paola/medium/it_IT-paola-medium; do
  n=$(basename $v)
  [ -f $S/voices/$n.onnx ] || { curl -sSLf -o $S/voices/$n.onnx $B/$v.onnx && curl -sSLf -o $S/voices/$n.onnx.json $B/$v.onnx.json; }
done
i=0
while IFS=$'\t' read -r lang voice text key; do
  i=$((i+1))
  out=$S/tts2/$lang-$(printf %02d $i).wav
  [ -f $out ] && continue
  echo "$text" | $S/venv/bin/piper -m $S/voices/$voice.onnx -f $S/raw/$lang-$i.wav >/dev/null 2>&1
  ffmpeg -nostdin -loglevel error -y -i $S/raw/$lang-$i.wav -ar 16000 -ac 1 $out
done < tools/spike/phrases.tsv
ls $S/tts2
