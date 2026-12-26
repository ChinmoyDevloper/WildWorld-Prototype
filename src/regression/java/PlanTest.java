package com.wildworld.worldgen.village;
import java.util.*;
public class PlanTest {
 public static void main(String[] args) {
    int ok=0;
    for(int seed=0;seed<100;seed++){
        var slope=VillagePlan.create(seed,(x,z)->Math.floorDiv(x+z,20));
        if(slope==null)continue;
        for(int i=0;i<VillagePlan.N;i++){
            if(slope.paving[i]==VillagePlan.EMPTY)continue;
            for(int d:VillagePlan.DIR)if(slope.paving[i+d]!=VillagePlan.EMPTY &&
                    Math.abs(slope.paving[i]-slope.paving[i+d])>1)throw new AssertionError("road step");
        }
        for(var lot:slope.lots)if(slope.paving[lot.entrance()+VillagePlan.W*lot.face()]!=lot.rise())
            throw new AssertionError("porch grade");
    }
    for(int n=0;n<300;n++){
        var p=VillagePlan.create(n,(x,z)->0);
        if(p==null)continue;
        ok++;
        if(!Arrays.equals(p.encode(),VillagePlan.create(n,(x,z)->0).encode()))throw new AssertionError("non-deterministic layout");
        if(n%2==0)p.boardwalkEdges();
        if(p.lots.size()<11||p.lots.size()>13)throw new AssertionError();
        if(!Arrays.equals(p.encode(), VillagePlan.decode(p.encode()).encode()))throw new AssertionError();
        if(p.lots.stream().filter(l->l.style()==12).count()!=1)throw new AssertionError();
        var visited=new boolean[VillagePlan.N];
        var todo=new ArrayDeque<Integer>();
        todo.add(VillagePlan.at(0,1));
        while(!todo.isEmpty()){
            int i=todo.remove();
            if(visited[i]) continue;
            visited[i]=true;
            for(int d:VillagePlan.DIR)if(Math.abs(p.paving[i]-p.paving[i+d])<=1)todo.add(i+d);
        }
        for(var l:p.lots){
            if(!visited[l.entrance()])throw new AssertionError();
            for(int dx=-6;dx<=8;dx++)for(int dz=-6;dz<=6;dz++)
                if(p.paving[VillagePlan.at(l.x()+dx,l.z()+dz)]!=VillagePlan.EMPTY)
                    throw new AssertionError("annex or canopy collision");
            for(var b:p.lots)if(l!=b && Math.abs(l.x()-b.x())<15 && Math.abs(l.z()-b.z())<13)throw new AssertionError();
            for(int a=-5;a<=5;a++)for(int b=-5;b<=5;b++)
                if(p.paving[VillagePlan.at(l.x()+a,l.z()+b)]!=VillagePlan.EMPTY)throw new AssertionError();
        }
        for(int s:new int[]{1,-1})if(!visited[VillagePlan.at(-s*16,s*33)]||!visited[VillagePlan.at(8*s,s)])throw new AssertionError();
    }
    System.out.println("Valid planned sites "+ok+"/300");
    if(ok<250)throw new AssertionError("too many rejected flat sites");
 }
}
