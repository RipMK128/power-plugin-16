#!/bin/bash
# Tries the voice feature, the chat and the upgrade of an old config.yml without a server:
#   PipelineTest  a player's voice from Simple Voice Chat to words
#   MeantTest     which words are for a power: all 50 names, how they are misheard, and everyday talk that isn't for it
#   ServerTest    the real PowerChat on an imitation server, and a config.yml from 2.4.0
# run.sh <folder with the plugin's classes> <the libraries, with : between them> <a folder to work in>
cd "$(dirname "$0")/.." || exit 1
CLASSES=$1; LIBS=$2; OUT=$3; J="${JAVA_HOME:+$JAVA_HOME/bin/}"; WORDS=src/main/resources/chat
[ -d "$CLASSES" ] && [ -n "$OUT" ] || { echo "run.sh <classes> <libraries> <work folder>"; exit 1; }
rm -rf "$OUT"; mkdir -p "$OUT/api" "$OUT/classes/META-INF/services" "$OUT/server"
awk -v out="$OUT/api/" '/^\/\/\/\/ /{f=out $2; d=f; sub("/[^/]*$","",d); system("mkdir -p \"" d "\""); next} f{print > f}' tests/voicechat-api.txt
echo com.mythicpowers.chat.FakeRegistries > "$OUT/classes/META-INF/services/io.papermc.paper.registry.RegistryAccess"
CP="$OUT/classes:$CLASSES:$LIBS"
"${J}javac" --release 21 -nowarn -proc:none -d "$OUT/classes" -cp "$CP" $(find "$OUT/api" -name '*.java') tests/*.java 2>&1 | grep -v '^Note:'
"${J}java" -cp "$CP" com.mythicpowers.chat.PipelineTest $WORDS > "$OUT/1.txt" 2>&1 & A=$!
"${J}java" -cp "$CP" com.mythicpowers.chat.MeantTest $WORDS > "$OUT/2.txt" 2>&1 & B=$!
"${J}java" -cp "$CP" com.mythicpowers.chat.ServerTest "$OUT/server" src/main/resources tests/config-2.4.0.yml > "$OUT/3.txt" 2>&1 & C=$!
FAILED=0; for p in $A $B $C; do wait $p || FAILED=1; done
cat "$OUT/1.txt" "$OUT/2.txt" "$OUT/3.txt"
[ $FAILED = 0 ] && echo "All tests passed." || { echo "Some tests failed."; exit 1; }
