package catan.board;

import java.util.Objects;

public class Robber {
    private HexTile currentHex;

    public Robber(HexTile startingHex) {
        currentHex = Objects.requireNonNull(startingHex);
    }

    public HexTile getCurrHexTile() {
        return currentHex;
    }

    public void moveRobberHex(HexTile hex) {
        currentHex = Objects.requireNonNull(hex);
    }
}
