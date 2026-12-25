"""Blender background build: transform CC0 scans to a LibGDX G3DJ skinned mesh.
Bone placements are approximate, tailored to crouched source poses. Refit in Blender
for production-quality animation. Runtime two-bone reach IK is in Scene.java.
"""
import bpy, math, json, sys, os
from mathutils import Vector
from collections import defaultdict

src, dest, name = sys.argv[sys.argv.index('--')+1:]
os.makedirs(dest,exist_ok=True)
bpy.ops.wm.read_factory_settings(use_empty=True)
bpy.ops.import_scene.gltf(filepath=src)
mesh=next(o for o in bpy.context.scene.objects if o.type=='MESH')
bpy.context.view_layer.objects.active=mesh
mesh.data.calc_loop_triangles()
# Input source is centered: Blender X left/right, -Y front, Z up.
# Points specify bone pivots and child endpoints in that frame.
bones=[
 ('pelvis',None,(0,.10,-.66),(0,.07,-.30)),
 ('spine','pelvis',(0,.07,-.30),(0,.06,.36)),
 ('neck','spine',(0,.06,.36),(0,-.13,.57)),
 ('head','neck',(0,-.13,.57),(0,-.24,.89)),
]
for side,sgn in [('L',1),('R',-1)]:
 def p(x,y,z):return (x*sgn,y,z)
 bones += [
  ('shoulder_'+side,'spine',p(.34,.04,.39),p(.47,.06,.28)),
  ('upperarm_'+side,'shoulder_'+side,p(.47,.06,.28),p(.70,-.12,-.26)),
  ('forearm_'+side,'upperarm_'+side,p(.70,-.12,-.26),p(.35,-.51,-.42)),
  ('hand_'+side,'forearm_'+side,p(.35,-.51,-.42),p(.25,-.52,-.67)),
  ('thigh_'+side,'pelvis',p(.25,.12,-.59),p(.42,-.13,-.67)),
  ('shin_'+side,'thigh_'+side,p(.42,-.13,-.67),p(.34,-.48,-.76)),
  ('foot_'+side,'shin_'+side,p(.34,-.48,-.76),p(.28,-.65,-.82)),
 ]
arm=bpy.data.armatures.new(name+'_skeleton');rig=bpy.data.objects.new(name+'_skeleton',arm);bpy.context.collection.objects.link(rig);bpy.context.view_layer.objects.active=rig
bpy.ops.object.mode_set(mode='EDIT')
for n,parent,a,b in bones:
 eb=arm.edit_bones.new(n);eb.head=a;eb.tail=b
 if parent:eb.parent=arm.edit_bones[parent]
bpy.ops.object.mode_set(mode='OBJECT')
groups=[mesh.vertex_groups.new(name=n) for n,_,_,_ in bones]
def distance(p,a,b):
 a,b=Vector(a),Vector(b); d=b-a; t=max(0,min(1,(p-a).dot(d)/d.length_squared));return (p-a-t*d).length
weights=[]
for v in mesh.data.vertices:
 p=v.co;ds=[]
 for i,(n,_,a,b) in enumerate(bones):
  d=distance(p,a,b)
  if n.endswith('_L') and p.x<-.08 or n.endswith('_R') and p.x>.08:d+=.45
  if n.startswith(('thigh','shin','foot')) and p.z>-.44:d+=.4
  ds.append((d,i))
 nearest=sorted(ds)[:2]; inv=[1/(.03+d)**3 for d,i in nearest];total=sum(inv)
 wt=[(i,iv/total) for (_,i),iv in zip(nearest,inv)]
 weights.append(wt)
 for i,w in wt:groups[i].add([v.index],w,'REPLACE')
mod=mesh.modifiers.new('Skeleton','ARMATURE');mod.object=rig;mesh.parent=rig
# Save editable rig outside runtime assets; optional artists' deliverable.
if os.getenv('SAVE_BLEND'):bpy.ops.wm.save_as_mainfile(filepath=os.path.join(dest,name+'.blend'))
def xyz(p):return [round(p[0],5),round(p[2]+.95,5),round(-p[1],5)]
def normal(p):return [round(p[0],5),round(p[2],5),round(-p[1],5)]
def rel(p,q):return [round(a-b,5) for a,b in zip(xyz(p),xyz(q))]
pivots={n:a for n,_,a,_ in bones}
children=defaultdict(list)
for n,parent,a,b in bones:children[parent].append(n)
def node(n,parent):
 return dict(id=n,translation=rel(pivots[n],pivots[parent]) if parent else xyz(pivots[n]),children=[node(c,n) for c in children[n]])
# Export indexed mesh with a vertex split per UV and normal seam.
data=mesh.data;uv=data.uv_layers.active.data
vertices=[];indices=[];cloth_indices=[];lookup={}
for tri in data.loop_triangles:
 center=sum((data.vertices[i].co for i in tri.vertices),Vector())/3
 # Dark, sleeveless domestic clothing. Keep the face and long arms uncovered.
 clothed=name=='adult' and abs(center.x)<.34 and -.69<center.z<.30
 target_indices=cloth_indices if clothed else indices
 for loopid in tri.loops:
  loop=data.loops[loopid];i=loop.vertex_index;v=data.vertices[i]
  tex=uv[loopid].uv;n=loop.normal
  key=(i,round(tex.x,6),round(tex.y,6),*normal(n))
  if key not in lookup:
   lookup[key]=len(lookup)
   wt=weights[i];vertices += xyz(v.co)+normal(n)+[round(tex.x,6),round(1-tex.y,6),wt[0][0],round(wt[0][1],6),wt[1][0],round(wt[1][1],6)]
  target_indices.append(lookup[key])
assert len(lookup)<65536
texture=name+'.jpg'
im=next((i for i in bpy.data.images if i.name.lower().startswith('diffuse')),None)
assert im is not None
im.scale(1024,1024);im.file_format='JPEG';im.filepath_raw=os.path.join(dest,texture);im.save()
output={'version':[0,1],'id':name,
 'meshes':[{'attributes':['POSITION','NORMAL','TEXCOORD0','BLENDWEIGHT0','BLENDWEIGHT1'],'vertices':vertices,'parts':[{'id':'skin','type':'TRIANGLES','indices':indices}]}],
 'materials':[{'id':'fur','diffuse':[1,1,1],'textures':[{'id':'diffuse','filename':texture,'type':'DIFFUSE'}]}],
 'nodes':[node(n,None) for n in children[None]]+[{'id':'mesh','parts':[{'meshpartid':'skin','materialid':'fur','bones':[{'node':n,'translation':xyz(a)} for n,_,a,_ in bones]}]}]}
if cloth_indices:
 output['meshes'][0]['parts'].append({'id':'clothing','type':'TRIANGLES','indices':cloth_indices})
 output['materials'].append({'id':'dark_clothes','diffuse':[.16,.14,.18]})
 output['nodes'][-1]['parts'].append({'meshpartid':'clothing','materialid':'dark_clothes','bones':[{'node':n,'translation':xyz(a)} for n,_,a,_ in bones]})
with open(os.path.join(dest,name+'.g3dj'),'w') as f:json.dump(output,f,separators=(',',':'))
print(name,'vertices',len(lookup),'triangles',len(indices)//3,'bones',len(bones))
