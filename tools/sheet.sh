#!/bin/zsh
# Puts the self-test pictures matching $1 side by side: tools/sheet.sh 'd-0*' out.png [columns] [width]
cd "$(dirname "$0")/../run-selftest/screenshots"; f=(${~1}); c=${3:-3}; w=${4:-560}
/opt/homebrew/bin/ffmpeg -y -loglevel error $(for i in $f; do echo -n "-i $i "; done | xargs -n1 echo) -filter_complex "$(for ((i=0;i<$#f;i++)); do echo -n "[$i]scale=$w:-1[v$i];"; done)$(for ((i=0;i<$#f;i++)); do echo -n "[v$i]"; done)xstack=inputs=${#f}":layout="$(for ((i=0;i<$#f;i++)); do x=$((i%c)); y=$((i/c)); h=$((w*9/16)); echo -n "$((x*w))_$((y*h))|"; done | sed 's/|$//'):fill=black" -frames:v 1 /tmp/$2 && ls -la /tmp/$2
