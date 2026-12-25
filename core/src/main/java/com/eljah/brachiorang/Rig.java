package com.eljah.brachiorang;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.model.Node;
import com.badlogic.gdx.math.*;

/** Two-segment IK on the actual weighted skeleton. Joint targets in chart metres. */
final class Rig {
    private Rig(){}
    static void aim(ModelInstance i,String upper,String lower,String end,Vector3 target,Vector3 bend,float stretch){
        Node a=i.getNode(upper),b=i.getNode(lower),c=i.getNode(end);
        if(a==null||b==null||c==null)return;
        Matrix4 inverse=new Matrix4(i.transform).inv();
        Vector3 goal=new Vector3(target).mul(inverse);
        Vector3 pole=new Vector3(bend).rot(inverse).nor();
        Vector3 start=a.globalTransform.getTranslation(new Vector3());
        Vector3 direction=new Vector3(goal).sub(start);
        if(direction.len2()<.00001f)return;
        float l1=b.translation.len()*stretch,l2=c.translation.len()*stretch;
        if(l1<.01f||l2<.01f)return;
        b.translation.setLength(l1);c.translation.setLength(l2);
        float d=MathUtils.clamp(direction.len(),Math.abs(l1-l2)+.001f,l1+l2-.001f);
        direction.nor();goal.set(start).mulAdd(direction,d);
        pole.mulAdd(direction,-pole.dot(direction));
        if(pole.len2()<.0001f){pole.set(Math.abs(direction.x)<.9f?1:0,Math.abs(direction.x)<.9f?0:1,0);pole.mulAdd(direction,-pole.dot(direction));}
        pole.nor();
        float along=(l1*l1+d*d-l2*l2)/(2*d);
        Vector3 elbow=new Vector3(start).mulAdd(direction,along).mulAdd(pole,(float)Math.sqrt(Math.max(0,l1*l1-along*along)));
        rotateToward(a,b.translation,elbow);
        i.calculateTransforms();
        rotateToward(b,c.translation,goal);
        i.calculateTransforms();
    }
    static void rotateToward(Node node,Vector3 restDirection,Vector3 modelTarget){
        Vector3 target=new Vector3(modelTarget);
        if(node.getParent()!=null)target.mul(new Matrix4(node.getParent().globalTransform).inv());
        target.sub(node.translation).nor();
        if(target.len2()>.0001f)node.rotation.setFromCross(new Vector3(restDirection).nor(),target);
    }
}
