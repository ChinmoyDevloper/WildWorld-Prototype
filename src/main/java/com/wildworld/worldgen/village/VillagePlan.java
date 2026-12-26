package com.wildworld.worldgen.village;

import java.util.*;
import java.util.function.IntBinaryOperator;

/** Immutable local blueprint. A single flood from the square routes all branches. */
final class VillagePlan {
    static final int W = 89, N = W*101;
    static int at(int x,int z) { return (z+50)*W+x+44; }
    static int x(int i) { return i%W-44; }
    static int z(int i) { return i/W-50; }
    static final int[] DIR = {1,-1,W,-W};
    record Lot(int x,int z,int face,int style,int rise) {
        int entrance() { return at(x,z-8*face); }
    }
    final List<Lot> lots;
    final int[] paving;
    static final int EMPTY = -100;
    private VillagePlan(List<Lot> lots,int[] paving) {
        this.lots=List.copyOf(lots);
        this.paving=paving;
    }

    // Add a dedicated edge strip outside the three-wide walkways. Keep landing gaps.
    void boardwalkEdges() {
        for(int i=W+1;i<N-W-1;i++){
            if(paving[i]!=EMPTY || Math.abs(x(i))>=44 || Math.abs(z(i))>=50)continue;
            boolean adjacent=false;
            for(int d:DIR)if(paving[i+d]==0)adjacent=true;
            if(!adjacent || Math.abs(x(i))<=5 && Math.abs(z(i))<=5)continue;
            boolean reserved=false;
            for(Lot l:lots)if(x(i)>=l.x-6 && x(i)<=l.x+8 && Math.abs(z(i)-l.z)<=6)reserved=true;
            for(int s:new int[]{-1,1})if((Math.abs(x(i)-8*s)<=2 && z(i)*s>=3 && z(i)*s<=7)
                    || (Math.abs(x(i)+16*s)<=2 && z(i)*s>=35 && z(i)*s<=44))reserved=true;
            if(!reserved)paving[i]=RAIL;
        }
    }
    static final int RAIL=8;
    static VillagePlan create(long seed, IntBinaryOperator ground) {
        Random rng=new Random(seed);
        int count=11+rng.nextInt(3);
        for(int retry=0;retry<12;retry++){
            Planner p=new Planner();
            if(!p.reserve(-5,-5,5,5,false)) throw new IllegalStateException();
            for(int s:new int[]{-1,1}) {
                p.reserve(s*8-2,Math.min(3*s,7*s),s*8+2,Math.max(3*s,7*s),true);
                p.reserve(-s*16-2,Math.min(35*s,44*s),-s*16+2,Math.max(35*s,44*s),true);
                p.destinations.add(at(s*8,s));
                p.destinations.add(at(-s*16,33*s));
            }
            List<Lot> houses=new ArrayList<>();
            for(int k=0;k<480 && houses.size()<(retry>=6?11:count);k++){
                int x=rng.nextInt(69)-34,z=rng.nextInt(83)-41;
                int s=z<0?-1:1;
                if(Math.abs(z)<10 || Math.abs(z)<17 && Math.abs(x)<16)continue;
                int index=houses.size();
                int style=index==0?12:index==12?0:index;
                int y=ground.applyAsInt(x,z);
                int low=y, high=y;
                for(int dx:new int[]{-5,0,6}) for(int dz:new int[]{-5,0,5}){
                    int h=ground.applyAsInt(x+dx,z+dz);
                    low=Math.min(low,h);high=Math.max(high,h);
                }
                if(high-low>6)continue;
                // Full extent including stone annex, rotor tips, turrets and porch landing.
                if(!p.reserve(x-6,z-(s>0?8:6),x+8,z+(s>0?6:8),true))continue;
                Lot lot=new Lot(x,z,s,style,Math.clamp((2*y+low+high)/4,-5,4));
                houses.add(lot);
                p.destinations.add(lot.entrance());
            }
            if(houses.size()<11)continue;
            // Landings are open in front of each porch. The rotor clears walking height.
            for(Lot l:houses)for(int dx=-2;dx<=2;dx++)
                for(int d=7;d<=8;d++)p.blocked[at(l.x+dx,l.z-d*l.face)]=false;
            VillagePlan result=p.route(houses,ground);
            if(result!=null)return result;
        }
        return null;
    }

    private static final class Planner {
        final boolean[] occupied=new boolean[N],blocked=new boolean[N];
        final List<Integer> destinations=new ArrayList<>();
        boolean reserve(int a,int b,int c,int d,boolean obstacle) {
            for(int x=a-1;x<=c+1;x++)for(int z=b-1;z<=d+1;z++)
                if(occupied[at(x,z)])return false;
            for(int x=a;x<=c;x++)for(int z=b;z<=d;z++){
                occupied[at(x,z)]=true;
                blocked[at(x,z)]=obstacle;
            }
            return true;
        }
        boolean free(int i) {
            if(Math.abs(x(i))>42 || Math.abs(z(i))>48)return false;
            for(int a=-1;a<=1;a++)for(int b=-1;b<=1;b++)
                if(blocked[i+a+b*W])return false;
            return true;
        }
        VillagePlan route(List<Lot> lots, IntBinaryOperator ground) {
            int[] prev=new int[N],queue=new int[N],road=new int[N];
            Arrays.fill(road,EMPTY);
            int head=0,tail=1;
            queue[0]=prev[at(0,0)]=at(0,0);
            while(head<tail){
                int i=queue[head++];
                for(int d:DIR)if(prev[i+d]==0 && free(i+d)){
                    prev[i+d]=i; queue[tail++]=i+d;
                }
            }
            for(int dest:destinations) {
                if(prev[dest]==0)return null;
                for(int i=dest;i!=at(0,0);i=prev[i])
                    for(int a=-1;a<=1;a++)for(int b=-1;b<=1;b++) road[i+a+b*W]=0;
            }
            for(int x=-5;x<=5;x++)for(int z=-5;z<=5;z++)road[at(x,z)]=0;
            // Grade the connected network toward sampled heights. Fixed pads constrain
            // both directions, so no adjacent walking surfaces differ by more than one.
            int[] fixed=new int[N];
            Arrays.fill(fixed,EMPTY);
            for(int x=-5;x<=5;x++)for(int z=-5;z<=5;z++)fixed[at(x,z)]=0;
            for(int s:new int[]{-1,1}){
                for(int a=-2;a<=2;a++){
                    fixed[at(s*8+a,2*s)]=0;
                    fixed[at(-s*16+a,34*s)]=0;
                }
            }
            for(Lot l:lots)for(int a=-1;a<=1;a++)fixed[l.entrance()+a+l.face*W]=l.rise;
            for(int i=0;i<N;i++)if(road[i]!=EMPTY)
                road[i]=fixed[i]!=EMPTY?fixed[i]:Math.clamp(ground.applyAsInt(x(i),z(i)),-5,4);
            for(int pass=0;pass<10;pass++)for(int i=0;i<N;i++)if(road[i]!=EMPTY && fixed[i]==EMPTY)
                for(int d:DIR)if(road[i+d]!=EMPTY)road[i]=Math.min(road[i],road[i+d]+1);
            for(int pass=0;pass<10;pass++)for(int i=0;i<N;i++)if(road[i]!=EMPTY && fixed[i]==EMPTY)
                for(int d:DIR)if(road[i+d]!=EMPTY)road[i]=Math.max(road[i],road[i+d]-1);
            for(int i=0;i<N;i++)if(road[i]!=EMPTY)for(int d:DIR)
                if(road[i+d]!=EMPTY && Math.abs(road[i]-road[i+d])>1)return null;
            return new VillagePlan(lots,road);
        }
    }

    int[] encode() {
        int size=1+5*lots.size();
        for(int y:paving)if(y!=EMPTY)size++;
        int[] data=new int[size];
        int k=0;
        data[k++]=lots.size();
        for(Lot l:lots){
            data[k++]=l.x;data[k++]=l.z;data[k++]=l.face;data[k++]=l.style;data[k++]=l.rise;
        }
        for(int i=0;i<N;i++)if(paving[i]!=EMPTY)data[k++]=i*16+paving[i]+6;
        return data;
    }
    static VillagePlan decode(int[] data) {
        List<Lot> lots=new ArrayList<>();
        int k=1;
        for(int i=0;i<data[0];i++)lots.add(new Lot(data[k++],data[k++],data[k++],data[k++],data[k++]));
        int[] road=new int[N];
        Arrays.fill(road,EMPTY);
        while(k<data.length){int v=data[k++];road[v/16]=v%16-6;}
        return new VillagePlan(lots,road);
    }
}

