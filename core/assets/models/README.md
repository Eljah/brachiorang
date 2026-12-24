# Asset provenance (CC0 1.0)
- Adult: https://mint.gg/free-3d-models/orangutan
- Infant: https://mint.gg/free-3d-models/baby-orangutan

Both source meshes are offered under CC0 1.0 including embedded textures. Build using
`bash tools/fetch-models.sh` (requires Blender 4.x and curl). Generated G3DJ/JPEG
files are intentionally not committed; CI builds them, and packages the results.
The source pose is seated/crouched, not a T-pose, so automatic weighting is only
an initial artist-editable rig. Set `SAVE_BLEND=1` to keep the Blender armature file.
