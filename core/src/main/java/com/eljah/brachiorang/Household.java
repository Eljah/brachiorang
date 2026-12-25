package com.eljah.brachiorang;
/** Persistent, inspectable results of each household chore. No external economy. */
public final class Household {
    public float fed=0, sleep=0, stoveTemperature=12, fuel=0;
    public int laundry=0, apricots=0, fruit=0, juice=0, bread=0, water=0;
    public int pension=0;
    public boolean telephonePaid=false, railingFixed=false, cableCrossed=false;
    public void tick(float dt){
        fuel=Math.max(0,fuel-dt*.004f);
        float target=fuel>0?65:12;
        stoveTemperature+=(target-stoveTemperature)*Math.min(1,dt*.07f);
    }
    public void delivered(int task){
        switch(task){
            case 2:laundry++;break;case 3:fuel+=1;break;case 4:pension=20;break;
            case 5:apricots++;break;case 6:fruit++;break;case 7:bread++;break;case 8:water++;break;
            default:break;
        }
    }
    public void worked(int task,float progress){
        switch(task){case 0:fed=progress;break;case 1:sleep=progress;break;default:break;}
    }
    public void completed(int task){
        switch(task){
            case 0:fed=1;break;case 1:sleep=1;break;case 4:pension=0;telephonePaid=true;break;
            case 6:juice+=fruit;fruit=0;break;case 9:railingFixed=true;break;default:break;
        }
    }
    public String summary(){
        return "Baby "+(int)(fed*100)+"% / sleep "+(int)(sleep*100)+"%  |  Stove "+(int)stoveTemperature+" C  |  Phone "+(telephonePaid?"paid":"unpaid")+"  |  Bread "+bread+"  |  Juice "+juice;
    }
}
