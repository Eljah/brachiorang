package com.eljah.brachiorang;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.IntAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute;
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
    final Array<Vector3> fixedCenters=new Array<Vector3>(); final com.badlogic.gdx.utils.FloatArray fixedRadii=new com.badlogic.gdx.utils.FloatArray();
    final Model box,sphere,cylinder,globe;
    final Texture concrete; boolean firstPerson;
    final Model adultMesh,babyMesh;
    final World w;
    XrHands xrHands;
    static final Color LEFT_READY=Color.valueOf("FFB342"), RIGHT_READY=Color.valueOf("65C8FF");
    final Vector3[] hands={new Vector3(),new Vector3()}; final boolean[] handKnown={false,false};
    static final Color CEMENT=Color.valueOf("A6A598"), RUST=Color.valueOf("7B4630"), DARK=Color.valueOf("343638"), WOOD=Color.valueOf("745745"), GLASS=Color.valueOf("536A6B"), CLOTH=Color.valueOf("35313A"), FUR=Color.valueOf("A75B2F"), FACE=Color.valueOf("634436"), GOLD=Color.valueOf("F2B756"), TEAL=Color.valueOf("58C9AD");
    Scene(World w){
        this.w=w; ModelBuilder b=new ModelBuilder();long a=VertexAttributes.Usage.Position|VertexAttributes.Usage.Normal|VertexAttributes.Usage.TextureCoordinates;
        box=b.createBox(1,1,1,new Material(),a);
        sphere=b.createSphere(1,1,1,12,10,new Material(),a);
        cylinder=b.createCylinder(1,1,1,10,new Material(),a);
        globe=b.createSphere(1,1,1,48,32,new Material(),a);
        Pixmap pixels=new Pixmap(64,64,Pixmap.Format.RGBA8888);java.util.Random noise=new java.util.Random(432);
        for(int py=0;py<64;py++)for(int px=0;px<64;px++){float v=.63f+noise.nextFloat()*.35f;pixels.setColor(v,v,v*.96f,1);pixels.drawPixel(px,py);}
        concrete=new Texture(pixels);pixels.dispose();concrete.setFilter(Texture.TextureFilter.Linear,Texture.TextureFilter.Linear);
        env.set(new ColorAttribute(ColorAttribute.AmbientLight,.50f,.43f,.36f,1));
        env.add(new DirectionalLight().set(1f,.79f,.48f,.15f,1f,.12f));
        env.add(new DirectionalLight().set(.24f,.34f,.45f,-1,-.2f,-.4f));
        adultMesh=load("adult");babyMesh=load("baby");
        build();
        for(ModelInstance i:fixed)curve(i);
        ModelInstance shell=shape(fixed,globe,Color.valueOf("4C5559"),World.SUN.x,World.SUN.y,World.SUN.z,2438,2438,2438);
        for(Material mat:shell.materials){mat.set(IntAttribute.createCullFace(GL20.GL_FRONT));mat.set(ColorAttribute.createEmissive(Color.valueOf("1B2025")));}
        ModelInstance sun=shape(fixed,globe,Color.valueOf("FFE9AF"),World.SUN.x,World.SUN.y,World.SUN.z,175,175,175);
        for(Material mat:sun.materials)mat.set(ColorAttribute.createEmissive(Color.valueOf("FFF1C3")));
        for(ModelInstance i:fixed){fixedCenters.add(i.transform.getTranslation(new Vector3()));fixedRadii.add(i.transform.getScale(new Vector3()).len()*.51f);}
    }
    Model load(String id){
        try{if(Gdx.files.internal("models/"+id+".g3dj").exists())return new G3dModelLoader(new JsonReader()).loadModel(Gdx.files.internal("models/"+id+".g3dj"));}catch(Exception e){Gdx.app.log("assets","Proxy model: "+e.getMessage());}
        return null;
    }
    ModelInstance shape(Array<ModelInstance> dst,Model m,Color c,float x,float y,float z,float sx,float sy,float sz){
        ModelInstance i=new ModelInstance(m); i.transform.setToTranslation(x,y,z).scale(sx,sy,sz);
        for(Material mat:i.materials){mat.set(ColorAttribute.createDiffuse(c));if(c==CEMENT)mat.set(TextureAttribute.createDiffuse(concrete));}
        dst.add(i);return i;
    }
    void block(float x,float y,float z,float sx,float sy,float sz,Color c){shape(fixed,box,c,x,y,z,sx,sy,sz);}
    void orb(Array<ModelInstance> dst,Color c,Vector3 p,float sx,float sy,float sz){shape(dst,sphere,c,p.x,p.y,p.z,sx,sy,sz);}
    void glow(Color c,Vector3 p,float size){
        ModelInstance i=shape(active,sphere,c,p.x,p.y-.045f,p.z,size,size*.66f,size);
        for(Material mat:i.materials)mat.set(ColorAttribute.createEmissive(c));
    }
    void line(Array<ModelInstance> dst,Vector3 a,Vector3 b,float thick,Color c){
        Vector3 d=new Vector3(b).sub(a),m=new Vector3(a).add(b).scl(.5f);
        ModelInstance i=shape(dst,cylinder,c,m.x,m.y,m.z,thick,d.len(),thick);
        i.transform.setToTranslation(m).rotate(new Quaternion().setFromCross(Vector3.Y,d.nor())).scale(thick,a.dst(b),thick);
    }
    void curve(ModelInstance i){
        Vector3 p=i.transform.getTranslation(new Vector3());
        Quaternion q=Shell.orientation(p.x,p.z,new Quaternion());
        Vector3 mapped=Shell.point(p,new Vector3());
        i.transform.setTranslation(0,0,0);i.transform.mulLeft(new Matrix4().setToTranslation(mapped).rotate(q));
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
        // Distant settlements on the other parts of the inner shell. No flat skybox.
        for(int k=0;k<48;k++){
            float lon=(r.nextFloat()-.5f)*World.RADIUS*6.0f,lat=(r.nextFloat()-.5f)*World.RADIUS*2.5f;
            if(Math.abs(lon)<120&&Math.abs(lat)<120)continue;
            for(int j=0;j<3;j++)block(lon+j*31,4,lat,25,27+r.nextFloat()*16,16,Color.valueOf("777D78"));
        }
        // Ironwork, exposed brick and objects in the family flat.
        for(int k=0;k<14;k++){
            block(10.4f+k*.31f,.70f,-2.56f,.045f,1.1f,.055f,RUST);
            if(k%2==0)block(10.4f+k*.31f,1.2f,-2.56f,.30f,.055f,.055f,DARK);
        }
        for(int k=0;k<24;k++){float px=1.2f+(k%8)*.27f,py=2.3f+(k/8)*.18f;block(px+(k/8%2)*.12f,py,2.59f,.24f,.13f,.055f,Color.valueOf("98654D"));}
        orb(fixed,Color.valueOf("D5D2BE"),new Vector3(4,1.16f,1.8f),.44f,.37f,.40f);
        line(fixed,new Vector3(4,1.32f,1.66f),new Vector3(4,1.51f,1.83f),.045f,DARK);
        line(fixed,new Vector3(3.9f,1.24f,1.8f),new Vector3(3.65f,1.47f,1.8f),.08f,DARK);
        for(int k=0;k<6;k++)block(5.2f+k*.23f,.49f,1.45f,.07f,.08f,1.06f,Color.valueOf("D4A277"));
        for(int k=0;k<3;k++){float bx=35+k*2;line(fixed,new Vector3(bx,.1f,2.08f),new Vector3(bx,2.3f,2.08f),.18f,WOOD);orb(fixed,Color.valueOf("6C7950"),new Vector3(bx,2.25f,2.08f),1.6f,.85f,.8f);}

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
    // Task-specific items are rendered both on their station and on the carrying foot.
    void item(Vector3 p,int task){
        switch(task){
            case 0: shape(active,cylinder,Color.valueOf("D6D8CE"),p.x,p.y,p.z,.18f,.29f,.18f);
                shape(active,cylinder,GOLD,p.x,p.y+.18f,p.z,.10f,.09f,.10f);break;
            case 1:case 2: shape(active,box,Color.valueOf("BD7A76"),p.x,p.y,p.z,.32f,.10f,.26f);break;
            case 3: shape(active,box,WOOD,p.x,p.y,p.z,.44f,.18f,.24f);break;
            case 4: shape(active,box,Color.valueOf("D4C4A7"),p.x,p.y,p.z,.32f,.045f,.20f);break;
            case 5:case 6: for(int k=0;k<3;k++)orb(active,task==5?GOLD:Color.valueOf("A74129"),new Vector3(p).add((k-1)*.12f,k==1?.08f:0,0),.15f,.15f,.15f);break;
            case 7:orb(active,Color.valueOf("C99D59"),p,.38f,.20f,.25f);break;
            case 8: shape(active,cylinder,Color.valueOf("7F9FA4"),p.x,p.y,p.z,.25f,.35f,.25f);
                shape(active,cylinder,DARK,p.x,p.y+.20f,p.z,.12f,.08f,.12f);break;
            case 9: for(int k=0;k<8;k++){float a=k*MathUtils.PI/4;orb(active,RUST,new Vector3(p).add(MathUtils.cos(a)*.13f,0,MathUtils.sin(a)*.13f),.11f,.10f,.11f);}break;
            default:orb(active,GOLD,p,.22f,.22f,.22f);
        }
    }
    void proxy(Vector3 p,float scale,Color clothes,boolean player){
        if(!player||!firstPerson){orb(active,clothes,new Vector3(p).add(0,.04f*scale,0),.76f*scale,1.0f*scale,.79f*scale);
        orb(active,FUR,new Vector3(p).add(0,.63f*scale,0),.55f*scale,.56f*scale,.60f*scale);
        orb(active,FACE,new Vector3(p).add(.20f*scale,.62f*scale,0),.33f*scale,.33f*scale,.43f*scale);
        }
        for(int s=0;s<2;s++){
            float z=s==0?-.47f:.47f;
            Vector3 shoulder=new Vector3(p).add(0,.28f*scale,z*scale);
            Vector3 hand=player&&w.grip[s]!=null&&(xrHands==null||!xrHands.assist[s])?w.grip[s].p:player&&handKnown[s]?hands[s]:new Vector3(p).add(.52f*scale,(player?1.1f:-.5f)*scale,z*scale);
            boolean attached=player&&w.grip[s]!=null&&(xrHands==null||!xrHands.assist[s]);
            limb(shoulder,hand,1.0f*scale,.24f*scale,new Vector3(-1,0,s==0?-1:1),attached);
            // Bright wrist marker is at the actual simulated wrist, never
            // at an arbitrary position on the screen.
            if(player&&xrHands!=null)glow(attached?TEAL:s==0?LEFT_READY:RIGHT_READY,hand,.20f);
            Vector3 hip=new Vector3(p).add(0,-.33f*scale,z*.55f*scale),foot=new Vector3(p).add(.22f*scale,-.85f*scale,z*.65f*scale);
            limb(hip,foot,.38f*scale,.18f*scale,new Vector3(1,0,0),false);
            if(player&&w.cargo[s])item(new Vector3(foot).add(.1f,0,0),w.training<6?0:w.taskIndex);
        }
    }
    ModelInstance npc(Model mesh,Vector3 p,float scale,Color clothes){
        if(mesh==null){proxy(p,scale,clothes,false);return null;}
        ModelInstance i=new ModelInstance(mesh);
        i.transform.setToTranslation(p.x,p.y-.85f*scale,p.z).rotate(Vector3.Y,90).scale(scale,scale,scale);
        Node upper=i.getNode("upperarm_L"), lower=i.getNode("forearm_L"), head=i.getNode("head");
        if(upper!=null)upper.rotation.setFromAxis(Vector3.Z,6*MathUtils.sin(w.clock*1.4f));
        if(lower!=null)lower.rotation.setFromAxis(Vector3.X,9*MathUtils.sin(w.clock*1.4f));
        if(head!=null)head.rotation.setFromAxis(Vector3.Y,6*MathUtils.sin(w.clock*.9f));
        i.calculateTransforms();active.add(i);return i;
    }
    void player(){
        if(adultMesh==null||firstPerson){proxy(w.body,1,CLOTH,true);return;}
        ModelInstance i=new ModelInstance(adultMesh);
        float yaw=90-MathUtils.atan2(w.facing.z,w.facing.x)*MathUtils.radiansToDegrees;
        i.transform.setToTranslation(w.body.x,w.body.y-.95f,w.body.z).rotate(Vector3.Y,yaw);
        i.calculateTransforms();
        for(int s=0;s<2;s++){
            String suffix=s==0?"_L":"_R";
            float z=s==0?-.47f:.47f;
            Vector3 hand=w.grip[s]!=null?new Vector3(w.grip[s].p):handKnown[s]?new Vector3(hands[s]):new Vector3(w.body).add(.55f,.7f,z);
            Rig.aim(i,"upperarm"+suffix,"forearm"+suffix,"hand"+suffix,hand,new Vector3(-1,0,s==0?-1:1),1.65f);
            float stride=w.grounded?.12f*MathUtils.sin(w.clock*7+s*MathUtils.PI):0;
            Vector3 foot=new Vector3(w.body).add(.15f+stride,-.91f,z*.65f);
            Rig.aim(i,"thigh"+suffix,"shin"+suffix,"foot"+suffix,foot,new Vector3(1,0,0),1);
            if(w.cargo[s])item(new Vector3(foot).add(.10f,0,0),w.training<6?0:w.taskIndex);
            if(w.grip[s]!=null)orb(active,TEAL,hand,.19f,.15f,.19f);
        }
        active.add(i);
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
            boolean left=xrHands!=null&&(w.grip[0]==null||xrHands.assist[0])&&xrHands.candidate[0]==h;
            boolean right=xrHands!=null&&(w.grip[1]==null||xrHands.assist[1])&&xrHands.candidate[1]==h;
            if(held)glow(TEAL,h.p,.31f);
            else if(left||right)glow(left?LEFT_READY:RIGHT_READY,h.p,.39f);
            else orb(active,w.body.dst(h.p)<World.REACH?GOLD:RUST,h.p,.22f,.16f,.22f);
        }
        player();
        // Suspended monorail trolley and floorless lift.
        shape(active,box,DARK,w.monorailX,3.83f,0,1.9f,.28f,1.35f);
        shape(active,box,RUST,w.monorailX,3.25f,0,1.65f,.17f,.95f);
        shape(active,box,CEMENT,25,w.liftY+.22f,0,1.8f,.22f,1.7f);
        for(float z:new float[]{-1,1})shape(active,box,RUST,25,w.liftY-.4f,z,.09f,1.2f,.09f);
        float sway=w.household.sleep<1?.055f*MathUtils.sin(w.clock*(w.taskIndex==1?4:1.4f)):0;
        Vector3 mother=new Vector3(6+sway,1.07f,1.7f);
        if(Math.abs(w.body.x-6)<23)npc(adultMesh,mother,.85f,CLOTH);
        Vector3 baby=new Vector3(mother).add(.30f,.32f,-.06f);
        ModelInstance child=Math.abs(w.body.x-6)<23?npc(babyMesh,baby,.34f,FUR):null;
        if(child!=null)for(String s:new String[]{"_L","_R"}){
            Vector3 grasp=new Vector3(mother).add(.18f,.36f,s.equals("_L")?-.19f:.19f);
            Rig.aim(child,"upperarm"+s,"forearm"+s,"hand"+s,grasp,new Vector3(0,0,s.equals("_L")?-1:1),1.0f);
        }
        if(w.household.fuel>0)orb(active,Color.valueOf("FF9B40"),new Vector3(4,.55f,1.42f),.38f,.35f,.055f);
        if(w.household.juice>0)shape(active,cylinder,Color.valueOf("9F3D35"),40,1.55f,1.65f,.25f,.35f,.25f);

        if(Math.abs(w.body.x-27)<23)npc(adultMesh,new Vector3(27,1.07f,2.05f),.92f,CLOTH);
        if(!w.finished && w.training>=6){
            World.Task t=w.current();float goal=w.delivered>=t.count||w.cargo[0]||w.cargo[1]?t.delivery:t.pickup;
            orb(active,GOLD,new Vector3(goal,2.85f,0),.39f,.39f,.39f);
            if(w.delivered+(w.cargo[0]?1:0)+(w.cargo[1]?1:0)<t.count)item(new Vector3(t.pickup,1.53f,1.2f),w.taskIndex);
        }
        if(w.training==4)item(new Vector3(w.body.x+.65f,1.1f,0),0);
        for(ModelInstance i:active)curve(i);
    }
    void draw(Camera cam){
        batch.begin(cam);
        for(int k=0;k<fixed.size;k++)if(cam.frustum.sphereInFrustum(fixedCenters.get(k),fixedRadii.get(k)))batch.render(fixed.get(k),env);
        for(ModelInstance i:active)batch.render(i,env);
        batch.end();
    }
    void dispose(){batch.dispose();box.dispose();sphere.dispose();cylinder.dispose();globe.dispose();concrete.dispose();if(adultMesh!=null)adultMesh.dispose();if(babyMesh!=null)babyMesh.dispose();}
}
