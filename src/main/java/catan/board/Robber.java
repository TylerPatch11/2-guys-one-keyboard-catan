package catan.board;

import catan.Player;

public class Robber {
    HexTile currentHexRobberIsOn = new HexTile();
    // public Robber(){
    //     currentHexRobberIsOn = hexTile.makeDesertTile(); not impelemted yet
    // }
    public HexTile getCurrHexTile(){
        return currentHexRobberIsOn;
    }
    public void moveRobberHex(HexTile hex){
        currentHexRobberIsOn = hex;
    }
}
