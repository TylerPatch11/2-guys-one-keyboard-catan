package catan.cards;
import catan.board.HexTile;
import catan.resources.ResourceType;
import catan.Player;
import catan.board.Edge;

public interface PlayerChoices {

// knight
    public HexTile chooseRobberHex();
    public Player chooseVictim(HexTile hex);

//mono  yop calls this
    public ResourceType chooseResource();

//road build
    public Edge chooseRoadLocation();
  
}
