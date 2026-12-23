#!/bin/bash
# Baut launcher/client/kaname-client.txt (die Mod als Base64-Text). Aufruf: build.sh <Werkzeugordner>
# Der Werkzeugordner braucht jdk/, ss.jar (SpecialSource), mc-mcp.jar, forge-mcp.jar, mcp-srg.srg und cl/*.jar.
set -e
W=$(realpath "$1"); cd "$(dirname "$0")"; O=$W/out; rm -rf "$O"; mkdir -p "$O/tools" "$O/classes"
"$W/jdk/bin/javac" -encoding UTF-8 -d "$O/tools" tools/Textures.java
cp -r assets "$O/classes/assets"
"$W/jdk/bin/java" -Djava.awt.headless=true -cp "$O/tools" Textures "$O/classes/assets" assets/kanamestrike/fonts ../launcher
"$W/jdk/bin/javac" -nowarn -encoding UTF-8 -source 8 -target 8 -cp "$W/mc-mcp.jar:$W/forge-mcp.jar:$(ls "$W"/cl/*.jar | tr '\n' ':')" -d "$O/classes" $(find src -name '*.java')
cp mcmod.info "$O/classes/"
cp ../launcher/client/network.json "$O/classes/assets/kanamestrike/"
mkdir -p "$O/classes/META-INF"
printf 'Manifest-Version: 1.0\nFMLCorePlugin: dev.kaname.strike.core.Plugin\nFMLCorePluginContainsFMLMod: true\nForceLoadAsMod: true\n\n' > "$O/classes/META-INF/MANIFEST.MF"
(cd "$O/classes" && zip -qr ../dev.jar META-INF/MANIFEST.MF . )
"$W/jdk/bin/java" -Xmx700m -cp "$W/ss.jar:$W/mc-mcp.jar:$W/forge-mcp.jar:$(ls "$W"/cl/*.jar | tr '\n' ':')" net.md_5.specialsource.SpecialSource --live -i "$O/dev.jar" -m "$W/mcp-srg.srg" -o "$O/kaname-client.jar" | grep -v % || true
base64 -w 120 "$O/kaname-client.jar" > ../launcher/client/kaname-client.txt
ls -la ../launcher/client
