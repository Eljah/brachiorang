package com.eljah.brachiorang;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.loader.G3dModelLoader;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.graphics.g3d.utils.DefaultShaderProvider;
import com.badlogic.gdx.graphics.g3d.shaders.DefaultShader;
import com.badlogic.gdx.graphics.g3d.model.Node;
import com.badlogic.gdx.math.*;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.JsonReader;

/** Stylized concrete district, suspended infrastructure, articulated character proxy. */
final class Scene {
    final ModelBatch batch=new ModelBatch(shaderProvider());
    static DefaultShaderProvider shaderProvider(){DefaultShader.Config c=new DefaultShader.Config();c.numBones=24;return new DefaultShaderProvider(c);}
    final Environment env=new Environment();
    final Array<ModelInstance> fixed=new Array<ModelInstance>(), active=new Array<ModelInstance>();
    final Model box,sphere,cylinder;
    final Model adultMesh,babyMesh;
    final World w;
    final Vector3[] hands={new Vector3(),new Vector3()}; final boolean[] handKnown={false,false};
    static final Color CEMENT=Color.valueOf("A6A598"), RUST=Color.valueOf("7B4630"), DARK=Color.valueOf("343638"), WOOD=Color.valueOf("745745"), GLASS=Color.valueOf("536A6B"), CLOTH=Color.valueOf("35313A"), FUR=Color.valueOf("A75B2F"), FACE=Color.valueOf("634436"), GOLD=Color.valueOf("F2B756"), TEAL=Color.valueOf("58C9AD");
    Scene(World w){
        this.w=w; ModelBuilder b=new ModelBuilder();long a=VertexAttributes.Usage.Position|VertexAttributes.Usage.Normal;
        box=b.createBox(1,1,1,new Material(),a);
        sphere=b.createSphere(1,1,1,12,10,new Material(),a);
        cylinder=b.createCylinder(1,1,1,10,new Material(),a);
        env.set(new ColorAttribute(ColorAttribute.AmbientLight,.50f,.43f,.36f,1));
        env.add(new DirectionalLight().set(1f,.79f,.48f,.15f,1f,.12f));
        env.add(new DirectionalLight().set(.24f,.34f,.45f,-1,-.2f,-.4f));
        adultMesh=load("adult");babyMesh=load("baby");
        build();
    }
    Model load(String id){
        try{if(Gdx.files.internal("models/"+id+".g3dj").exists())return new G3dModelLoader(new JsonReader()).loadModel(Gdx.files.internal("models/"+id+".g3dj"));}catch(Exception e){Gdx.app.log("assets","Proxy model: "+e.getMessage());}
        return null;
    }
    ModelInstance shape(Array<ModelInstance> dst,Model m,Color c,float x,float y,float z,float sx,float sy,float sz){
        ModelInstance i=new ModelInstance(m); i.transform.setToTranslation(x,y,z).scale(sx,sy,sz);
        for(Material mat:i.materials)mat.set(ColorAttribute.createDiffuse(c));
        dst.add(i);return i;
    }
    void block(float x,float y,float z,float sx,float sy,float sz,Color c){shape(fixed,box,c,x,y,z,sx,sy,sz);}
    void orb(Array<ModelInstance> dst,Color c,Vector3 p,float sx,float sy,float sz){shape(dst,sphere,c,p.x,p.y,p.z,sx,sy,sz);}
    void line(Array<ModelInstance> dst,Vector3 a,Vector3 b,float thick,Color c){
        Vector3 d=new Vector3(b).sub(a),m=new Vector3(a).add(b).scl(.5f);
        ModelInstance i=shape(dst,cylinder,c,m.x,m.y,m.z,thick,d.len(),thick);
        i.transform.setToTranslation(m).rotate(new Quaternion().setFromCross(Vector3.Y,d.nor())).scale(thick,a.dst(b),thick);
    }
    void build(){
        java.util.Random r=new java.util.Random(723);
        for(World.Zone z:w.rooms){
            float l=z.end-z.start,x=(z.start+z.end)/2;
            block(x,-.15f,0,l,.3f,5.4f,CEMENT);
            block(x,3.90f,0,l,.38f,5.6f,CEMENT);
            block(x,1.85f,2.72f,l,3.7f,.20f,Color.valueOf("8D8C7E"));
            block(x,.57f,-2.65f,l,.14f,.08f,RUST);
            for(float h=z.start+.3f;h<z.end;h+=1.6f){
                block(h,1.95f,2.58f,.95f,1.45f,.07f,DARK);
                block(h,1.95f,2.53f,.81f,1.28f,.08f,GLASS);
                block(h,1.95f,2.48f,.06f,1.30f,.09f,WOOD);
                block(h,.50f,-2.65f,.06f,1.0f,.08f,RUST);
                // worn plaster and exposed brick
                block(h+.28f,3.2f-r.nextFloat()*.5f,2.60f,.22f+r.nextFloat()*.4f,.12f,.025f,WOOD);
            }
        }
        for(World.Hold h:w.holds)if(!h.moving){
            block(h.p.x,3.78f,h.p.z,.18f,.25f,.25f,RUST);
            block(h.p.x,3.54f,h.p.z,.35f,.10f,.30f,DARK);
        }
        // Continuous overhead beams linking the rooms, not a floor.
        block(23.3f,4.04f,0,47.8f,.23f,1.4f,RUST);
        block(74.7f,4.04f,0,20.2f,.23f,1.4f,RUST);
        for(int i=0;i<8;i++){
            float x=i*11+2;
            // Apartments are built outward into the shell; inverted city skyline.
            block(x,8.1f,8,8,10,5,Color.valueOf("938F80"));
            for(int f=0;f<5;f++)for(int j=0;j<4;j++){
                block(x-3+j*1.9f,4.5f+f*1.8f,5.43f,1.05f,.95f,.10f,GLASS);
                if((i+j+f)%3==0)block(x-3+j*1.9f,4.02f+f*1.8f,5.14f,1.35f,.15f,.65f,RUST);
            }
        }
        // A floorless lift rises into an old shaft, rail trolley between the bread and repair districts.
        block(25,5.8f,1.15f,.14f,4.8f,.14f,RUST);block(25,5.8f,-1.15f,.14f,4.8f,.14f,RUST);
        block(75,4.25f,0,6.6f,.18f,.23f,DARK);
        // Cable spans a gulf; track over the city.
        line(fixed,new Vector3(46,4.2f,0),new Vector3(65,4.2f,0),.075f,RUST);
        line(fixed,new Vector3(46,4.5f,-.8f),new Vector3(65,4.5f,-.8f),.04f,DARK);
        // Flat: stove, enamel kettle, radio, rug, bed.
        block(4,.50f,1.8f,.85f,1,.7f,DARK);
        block(4,2.0f,1.8f,.21f,2.4f,.21f,DARK);
        block(6,.22f,1.45f,1.9f,.40f,1.2f,WOOD);
        block(6,.49f,1.45f,1.8f,.16f,1.1f,Color.valueOf("B58257"));
        block(2,.02f,0,2.4f,.03f,1.6f,Color.valueOf("984F42"));
        block(3,1.03f,1.8f,.7f,.35f,.34f,DARK);
        // Laundry, firewood, fruit & telephone counter.
        for(int i=0;i<5;i++)block(11+i*.72f,2.25f,1.65f,.55f,.95f,.045f,i%2==0?CEMENT:Color.valueOf("AB7369"));
        line(fixed,new Vector3(10.5f,2.8f,1.65f),new Vector3(15,2.8f,1.65f),.025f,DARK);
        for(int i=0;i<12;i++)block(19+(i%4)*.42f,.25f+(i/4)*.23f,1.8f,.39f,.22f,.72f,WOOD);
        for(float x:new float[]{27,30,36,39,40,68,78,81})block(x,.68f,1.65f,1.4f,1.3f,.9f,WOOD);
        for(int i=0;i<12;i++)orb(fixed,i%2==0?Color.valueOf("D68E37"):Color.valueOf("A74129"),new Vector3(36+(i%4)*.24f,1.44f,1.3f+(i/4)*.25f),.22f,.22f,.22f);
        block(30,1.42f,1.65f,.43f,.23f,.30f,DARK);block(30,1.57f,1.65f,.53f,.12f,.15f,DARK);
        for(int i=0;i<5;i++)orb(fixed,Color.valueOf("CEAA6D"),new Vector3(67.4f+i*.25f,1.44f,1.7f),.23f,.25f,.42f);
        // Distant inner sun — actual illumination comes from below the shell.
        orb(fixed,Color.valueOf("FFEAB5"),new Vector3(40,-160,0),34,34,34);
    }
    /** Analytic two-bone limb, with an elbow/knee bend, rather than scaling a single rod. */
    Vector3 joint(Vector3 start,Vector3 end,float length,Vector3 bend){
        Vector3 delta=new Vector3(end).sub(start);
        float d=Math.min(delta.len(),2*length-.002f);
        if(delta.len2()<.0001f)delta.set(0,1,0);else delta.nor();
        Vector3 perpendicular=new Vector3(bend).mulAdd(delta,-bend.dot(delta));
        if(perpendicular.len2()<.001f)perpendicular.set(1,0,0);perpendicular.nor();
        return new Vector3(start).mulAdd(delta,d*.5f).mulAdd(perpendicular,(float)Math.sqrt(Math.max(0,length*length-d*d*.25f)));
    }
    void limb(Vector3 shoulder,Vector3 hand,float length,float width,Vector3 bend,boolean attached){
        Vector3 elbow=joint(shoulder,hand,length,bend);
        line(active,shoulder,elbow,width,FUR);line(active,elbow,hand,width*.78f,FUR);
        orb(active,FACE,elbow,width,width,width);orb(active,attached?TEAL:FACE,hand,width*1.2f,width*.85f,width);
    }
    void proxy(Vector3 p,float scale,Color clothes,boolean player){
        orb(active,clothes,new Vector3(p).add(0,.04f*scale,0),.76f*scale,1.0f*scale,.79f*scale);
        orb(active,FUR,new Vector3(p).add(0,.63f*scale,0),.55f*scale,.56f*scale,.60f*scale);
        orb(active,FACE,new Vector3(p).add(.20f*scale,.62f*scale,0),.33f*scale,.33f*scale,.43f*scale);
        for(int s=0;s<2;s++){
            float z=s==0?-.47f:.47f;
            Vector3 shoulder=new Vector3(p).add(0,.28f*scale,z*scale);
            Vector3 hand=player&&w.grip[s]!=null?w.grip[s].p:player&&handKnown[s]?hands[s]:new Vector3(p).add(.52f*scale,(player?1.1f:-.5f)*scale,z*scale);
            limb(shoulder,hand,1.0f*scale,.24f*scale,new Vector3(-1,0,s==0?-1:1),player&&w.grip[s]!=null);
            Vector3 hip=new Vector3(p).add(0,-.33f*scale,z*.55f*scale),foot=new Vector3(p).add(.22f*scale,-.85f*scale,z*.65f*scale);
            limb(hip,foot,.38f*scale,.18f*scale,new Vector3(1,0,0),false);
            if(player&&w.cargo[s])orb(active,GOLD,new Vector3(foot).add(.1f,0,0),.35f,.35f,.35f);
        }
    }
    void npc(Model mesh,Vector3 p,float scale,Color clothes){
        if(mesh==null){proxy(p,scale,clothes,false);return;}
        ModelInstance i=new ModelInstance(mesh);
        i.transform.setToTranslation(p.x,p.y-.85f*scale,p.z).rotate(Vector3.Y,90).scale(scale,scale,scale);
        Node upper=i.getNode("upperarm_L"), lower=i.getNode("forearm_L"), head=i.getNode("head");
        if(upper!=null)upper.rotation.setFromAxis(Vector3.Z,6*MathUtils.sin(w.clock*1.4f));
        if(lower!=null)lower.rotation.setFromAxis(Vector3.X,9*MathUtils.sin(w.clock*1.4f));
        if(head!=null)head.rotation.setFromAxis(Vector3.Y,6*MathUtils.sin(w.clock*.9f));
        i.calculateTransforms();active.add(i);
    }
    void update(){
        active.clear();
        float x=w.rideX;
        shape(active,box,Color.valueOf("89776D"),x,3.12f,0,2.7f,.25f,2.1f);
        shape(active,box,RUST,x-1.25f,2.65f,-.95f,.12f,1,.12f);
        shape(active,box,RUST,x+1.25f,2.65f,-.95f,.12f,1,.12f);
        shape(active,box,RUST,x,2.25f,-.95f,2.6f,.1f,.1f);
        for(World.Hold h:w.holds){
            if(Math.abs(h.p.x-w.body.x)>7)continue;
            boolean held=w.grip[0]==h||w.grip[1]==h;
            orb(active,held?TEAL:(w.body.dst(h.p)<World.REACH?GOLD:RUST),h.p,.22f,.16f,.22f);
        }
        proxy(w.body,1,CLOTH,true);
        // Suspended monorail trolley and floorless lift.
        shape(active,box,DARK,w.monorailX,3.83f,0,1.9f,.28f,1.35f);
        shape(active,box,RUST,w.monorailX,3.25f,0,1.65f,.17f,.95f);
        shape(active,box,CEMENT,25,w.liftY+.22f,0,1.8f,.22f,1.7f);
        for(float z:new float[]{-1,1})shape(active,box,RUST,25,w.liftY-.4f,z,.09f,1.2f,.09f);
        npc(adultMesh,new Vector3(6,1.07f,1.7f),.85f,CLOTH);
        npc(babyMesh,new Vector3(6.16f,1.52f,1.36f),.34f,FUR);
        npc(adultMesh,new Vector3(27,1.07f,2.05f),.92f,CLOTH);
        if(!w.finished && w.training>=6){
            World.Task t=w.current();float goal=w.cargo[0]||w.cargo[1]?t.delivery:t.pickup;
            orb(active,GOLD,new Vector3(goal,2.85f,0),.39f,.39f,.39f);
            orb(active,GOLD,new Vector3(t.pickup,1.18f,1.2f),.31f,.31f,.31f);
        }
    }
    void draw(Camera cam){
        batch.begin(cam);
        for(ModelInstance i:fixed)batch.render(i,env);
        for(ModelInstance i:active)batch.render(i,env);
        batch.end();
    }
    void dispose(){batch.dispose();box.dispose();sphere.dispose();cylinder.dispose();if(adultMesh!=null)adultMesh.dispose();if(babyMesh!=null)babyMesh.dispose();}
}
