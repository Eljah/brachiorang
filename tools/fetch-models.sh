#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
tmp=$(mktemp -d);trap 'rm -rf "$tmp"' EXIT
mkdir -p core/assets/models
for name in adult baby; do
    slug=orangutan;[ "$name" != baby ] || slug=baby-orangutan
    curl --retry 3 --fail --location "https://mint.gg/free-3d-models/download/$slug.glb" -o "$tmp/$name.glb"
    blender -b -t 2 --python tools/rig_models.py -- "$tmp/$name.glb" "$PWD/core/assets/models" "$name"
    test -s "core/assets/models/$name.g3dj"
done
