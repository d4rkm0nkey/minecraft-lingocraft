#!/usr/bin/env bash
# Builds the voice downloads of LingoCraft: the Piper voices converted by sherpa-onnx, with the eSpeak NG data cut
# down to the dictionaries of the five supported languages (saves 15 MB per voice), as
# build/voices/lingocraft-voice-<language>-<version>.zip.
# Every voice keeps all five dictionaries: eSpeak is set up once per process with the data of the first voice loaded,
# so after switching the learned language the next voice still reads from the first one's data.
# The zips go to the GitHub release voices-<version>; their SHA-256 and size into LanguageData.
set -euo pipefail
cd "$(dirname "$0")/../.."
VERSION=2
OUT=build/voices
WORK=.spike/voices-work
mkdir -p $OUT $WORK
B=https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models
# language  sherpa voice  eSpeak dictionary  license
while read -r language voice dict license; do
  id=lingocraft-voice-$language-$VERSION
  dir=$WORK/$id
  if [ ! -d $dir ]; then
    [ -f $WORK/$voice.tar.bz2 ] || curl -sSLf -o $WORK/$voice.tar.bz2 $B/$voice.tar.bz2
    rm -rf $WORK/$voice && tar xjf $WORK/$voice.tar.bz2 -C $WORK
    find $WORK/$voice/espeak-ng-data -maxdepth 1 -name '*_dict' ! -name en_dict ! -name de_dict ! -name fr_dict ! -name es_dict ! -name it_dict -delete
    mv $WORK/$voice $dir
    cat > $dir/LICENSES.txt <<TXT
LingoCraft voice $language, version $VERSION

$(basename $dir/*.onnx): Piper voice converted by sherpa-onnx (https://github.com/k2-fsa/sherpa-onnx), license: $license.
See MODEL_CARD and https://huggingface.co/rhasspy/piper-voices.

espeak-ng-data: eSpeak NG (https://github.com/espeak-ng/espeak-ng), GPL-3.0-or-later; only the dictionaries of
English, German, French, Spanish and Italian are included.
TXT
    if [ $language = fr_fr ]; then
      echo "
French voice fr_FR-siwis-medium: trained on the SIWIS French Speech Synthesis Database by Pierre-Edouard Honnet,
Alexandros Lazaridis, Philip N. Garner and Junichi Yamagishi, https://datashare.is.ed.ac.uk/handle/10283/2353,
CC BY 4.0; fine-tuned from a model trained on the Hi-Fi TTS dataset (CC BY 4.0)." >> $dir/LICENSES.txt
    fi
  fi
  rm -f $OUT/$id.zip
  (cd $WORK && zip -qr ../../$OUT/$id.zip $id)
  echo "$language $(sha256sum $OUT/$id.zip | cut -c1-64) $(stat -c %s $OUT/$id.zip)"
done <<LIST
en_us vits-piper-en_US-ljspeech-medium en public domain (LJ Speech)
de_de vits-piper-de_DE-thorsten-medium de CC0 (Thorsten-Voice)
fr_fr vits-piper-fr_FR-siwis-medium fr CC BY 4.0
es_es vits-piper-es_ES-davefx-medium es CC0
it_it vits-piper-it_IT-paola-medium it CC0
LIST
