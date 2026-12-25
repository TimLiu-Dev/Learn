#!/bin/bash
# Join clips of any size and frame rate into one film with even loudness.
#   tools/join_clips.sh film.mp4 shot1.mp4 shot2.mp4 shot3.mp4
# Vertical by default. For landscape:  W=1920 H=1080 tools/join_clips.sh ...
set -euo pipefail
[ $# -ge 2 ] || { echo "usage: $0 output.mp4 clip1.mp4 [clip2.mp4 ...]"; exit 1; }
out=$1; shift
W=${W:-1080}; H=${H:-1920}
tmp=$(mktemp -d); trap 'rm -rf "$tmp"' EXIT
i=0
for clip in "$@"; do
  # clips without sound get a silent track, otherwise joining fails
  if [ -n "$(ffprobe -v error -select_streams a -show_entries stream=index -of csv=p=0 "$clip")" ]; then a=0:a:0; else a=1:a; fi
  ffmpeg -v error -y -i "$clip" -f lavfi -i anullsrc=r=48000:cl=stereo -map 0:v:0 -map "$a" \
    -vf "scale=$W:$H:force_original_aspect_ratio=increase,crop=$W:$H,setsar=1,fps=30,format=yuv420p" \
    -c:v libx264 -crf 16 -c:a aac -ar 48000 -ac 2 -shortest "$tmp/$i.mp4"
  echo "file '$tmp/$i.mp4'" >> "$tmp/list.txt"
  i=$((i + 1))
done
ffmpeg -v error -y -f concat -safe 0 -i "$tmp/list.txt" -c:v copy -af loudnorm=I=-14:TP=-1.5 -c:a aac -ar 48000 -movflags +faststart "$out"
echo "saved $out ($i clips)"
