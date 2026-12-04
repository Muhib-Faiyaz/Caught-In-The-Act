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

private static final int tile=48;
private  int worldWidth ;
private  int worldHeight;
private  final int windowX=800, windowY=600;

private boolean right,left,up,down;
private WallMovement wallMovement;

private enum Phase {PLAYING , LOST , WON}
private Phase  phase = Phase.PLAYING;

private Hud hud;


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
    vars,put("finished",false);
 }


 @Override
 protected void initGame() {
    
    getGameScene().setBackgroundColor(Color.web("#202B38")); // NEW: HUD text is white

    getGameWorld().addEntityFactory(new gameEntityFactory());
    
    startRoom(new Room());
 }

private void startRoom(Room room) {
    String[] map = room.map;

    worldHeight = map.length * tile;
    worldWidth = map[0].length() * tile;
    wallMovement = new WallMovement(worldWidth, worldHeight);

    player = LoadRoom.loadRoom(map, tile);
    pHp = player.getComponent(HealthComponent.class);

    PatrolRoutes patrols = PatrolRoutes.load(tile);

    // Attach a brain to every G tile spawned by LoadRoom.
    for (Entity guard : getGameWorld().getEntitiesByType(Kind.GUARD)) {
        guard.addComponent(new GuardBrain(
                player,
                wallMovement,
                patrols.forGuard(guard)
        ));
    }

    var viewport = getGameScene().getViewport();
    viewport.setBounds(0, 0, worldWidth, worldHeight);
    viewport.bindToEntity(player, getAppWidth() / 2.0, getAppHeight() / 2.0);
}
 @Override 
 protected void initPhysics(){
    onCollisionBegin(Kind.PLAYER, Kind.COIN, (p,c)->{
        inc("score",1);
        play("pickup.wav"); // New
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
        player.getComponent(SpriteComponent.class).setMoving(length > 0); // NEW: before the early return
        if (length == 0) return;
        double step = 300 * Math.min(tpf,.05);

        wallMovement.move(player, dx / length * step, dy / length * step);

         
    } 


    private void finish(Phase next){
        if(phase != Phase.PLAYING) return;

        phase = next;
        up=down=left=right=false;
        player.getComponent(SpriteComponent.class).setMoving(false);

        set("finished", true);

        if(phase == Phase.WON){
            hud.setStatus("Confrats you Escaped! Press R to restart");
        }
        else{
            hud.setStatus("Caught! Press R to retry");
        }

    }
    @Override 
    protected void initUI(){
        hud =new Hud();
        hud.initUI();
    }
 
}