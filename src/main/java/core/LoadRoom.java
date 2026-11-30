package core;

import static com.almasb.fxgl.dsl.FXGL.spawn;
import com.almasb.fxgl.entity.Entity;
import com.almasb.fxgl.entity.SpawnData;

import javafx.scene.paint.Color;

public class LoadRoom {
    public static Entity loadRoom(String[] map,int tile){
        Entity player =null ;
        
        for(int i=0;i<map[0].length();i++){
            for (int j=0;j<map[i].length();j++){
                int x=j*tile;
                int y=i*tile;
                switch(map[i].charAt(j)){

                    case 'P'->{
                        int inset =(tile-40)/2;
                        SpawnData playerData= new SpawnData(x+inset,y+inset);
                        playerData.put("height",40).put("width",40);
                        player=spawn("player",playerData);
                        player.setZIndex(10);
                    }
                    case '#'->{
                        SpawnData wallData= new SpawnData(x,y);
                        wallData.put("width",tile).put("height",tile).put("color",Color.RED);
                        spawn("wall",wallData);
                    }
                    case 'C'->{
                        SpawnData coinData =new SpawnData(x+tile/2,y+tile/2);
                        coinData.put("Value",40);
                        spawn("coin",coinData);
                    }
                    case 'E'->{
                        SpawnData exitData= new SpawnData(x,y);
                        exitData.put("width",tile).put("height",tile).put("color",Color.GREEN);
                        Entity  Exit= spawn("exit",exitData);
                        Exit.setZIndex(0);
                    }
                    case '.'->{}
                    default -> throw new IllegalArgumentException(
                        "Unknown tile at column " + j + ", row " + i);

                }
            }
        }

        if(player == null)throw new IllegalArgumentException("Map has no P tile");
       
        return player;
    }

}

