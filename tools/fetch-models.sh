#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
tmp=$(mktemp -d);trap 'rm -rf "$tmp"' EXIT
mkdir -p core/assets/models
for name in adult baby; do
    slug=orangutan;[ "$name" != baby ] || slug=baby-orangutan
    curl --retry 3 --fail --location "https://mint.gg/free-3d-models/download/$slug.glb" -o "$tmp/$name.glb"
    hash=9eb416d33e0ac47bff865fb9959bb2fb6d82e5fc6b6915b46b8321adbb45e5dd
    [ "$name" != baby ] || hash=6f5693b2280c7e833061730da00353005ffabbc2b2dbecd42af1416e18347c06
    echo "$hash  $tmp/$name.glb" | sha256sum -c -
    blender -b -t 2 --python tools/rig_models.py -- "$tmp/$name.glb" "$PWD/core/assets/models" "$name"
    test -s "core/assets/models/$name.g3dj"
done
