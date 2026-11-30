package core;
import com.almasb.fxgl.app.GameApplication;
import com.almasb.fxgl.app.GameSettings;
import static com.almasb.fxgl.dsl.FXGL.*;
import com.almasb.fxgl.entity.Entity;
import com.almasb.fxgl.input.UserAction;
import javafx.scene.input.KeyCode;
import com.almasb.fxgl.entity.SpawnData;

import javafx.scene.paint.Color;

public class CoreApp extends GameApplication {
private Entity player;
private HealthComponent pHp;
private Entity coin;
private boolean right,left,up,down;
private final int worldWidth = 1600;
private final int worldHeight = 1200;

int windowX=800, windowY=600;
 public static void main(String[] args) { launch(args); }


 @Override
 protected void initSettings(GameSettings settings) {
 settings.setTitle("Caught In The Act");
 settings.setVersion("0.010");
 settings.setWidth(windowX);
 settings.setHeight(windowY);
 
 }

 @Override
 protected void initGameVars(java.util.Map<String,Object> vars){
    vars.put("score",0);
 }


 @Override
 protected void initGame() {
    
    getGameWorld().addEntityFactory(new gameEntityFactory());
    
    SpawnData playerData= new SpawnData(100,100);
    playerData.put("height",40).put("width",40);
    player = spawn("player",playerData);
    pHp =player.getComponent(HealthComponent.class);


    var viewPort = getGameScene().getViewport();
    viewPort.setBounds(0,0,worldWidth, worldHeight);
    viewPort.bindToEntity(player,getAppWidth()/2.0,getAppHeight()/2.0);

    
    SpawnData coinData =new SpawnData(200,300);
    coinData.put("Value",40);
    coin=spawn("coin",coinData);


    SpawnData wall1Data= new SpawnData(500,300);
    wall1Data.put("width",40).put("height",80).put("color",Color.RED);
    spawn("wall",wall1Data);

    SpawnData wall2Data= new SpawnData(300,500);
    wall2Data.put("width",100).put("height",40).put("color",Color.BISQUE);
     spawn("wall",wall2Data);
 


 
 }

 @Override 
 protected void initPhysics(){
    onCollisionBegin(Kind.PLAYER, Kind.COIN, (p,c)->{
        inc("score",1);
        c.removeFromWorld();

    });
 }

 private void bind(KeyCode key, String name , java.util.function.Consumer<Boolean> set){

    getInput().addAction(new UserAction(name) {
        @Override 
        protected void onActionBegin(){
            set.accept(true);
        }
        @Override 
        protected void onActionEnd(){
            set.accept(false);
        }
    }, key);
 }

 private boolean overlaps (double l, double u, double w, double h, double wl,double wu,double ww, double wh ){
    
    return (l<wl+ww) && (l+w>wl) && (u<wu+wh) && (u+h>wu);
 }

 private boolean blocked (double x, double y){

    if(x<0 || y<0 || x+ player.getInt("width")>worldWidth || y+player.getInt("height")>worldHeight) return true;

    for (Entity wall: getGameWorld().getEntitiesByType(Kind.WALL)){
        if (overlaps(x,y,player.getInt("width"),player.getInt("height"),
                    wall.getX(),wall.getY(),wall.getInt("width"),wall.getInt("height")))
                    
            
                    return true;
    }
    return false;
 }

private void move(double dx, double dy){
    int steps= Math.max(1,(int)Math.ceil(Math.max(Math.abs(dx),Math.abs(dy))));
    for(int i=0;i<steps;i++){
        moveOneStep(dx/steps,dy/steps);
    }
}
 private void moveOneStep(double dx,double dy){
    double x=player.getX();
    double y=player.getY();

    if (!blocked(x+dx,y)){
        x += dx;
    }
    if(!blocked(x,y+dy)){
        y+= dy;
    }
    player.setPosition(x,y);
 }
 @Override
 protected void initInput(){
     
    bind(KeyCode.D,"Right",v->right=v);
    bind(KeyCode.A,"Left",v->left=v);
    bind(KeyCode.W,"Up",v->up=v);
    bind(KeyCode.S,"Down",v->down=v);

    onKeyDown(KeyCode.E, ()->System.out.println(pHp.getHp()));
    }
    
    @Override 
    protected void onUpdate(double tpf){
        
        double dx=(right? 1:0) - (left? 1:0);
        double dy= (down? 1:0) - (up? 1:0);

        double length= Math.hypot(dx, dy);
        if (length == 0) return;
        double step = 300 * Math.min(tpf,.05);

        move((dx/length)*step,(dy/length)*step);

         
    } 


    @Override 
    protected void initUI(){
        Hud hud =new Hud();
        hud.initUI();
    }
 
}