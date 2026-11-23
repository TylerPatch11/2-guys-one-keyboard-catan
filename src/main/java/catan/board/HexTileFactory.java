package catan.board;

public class HexTileFactory {

    public HexTileFactory() {
    }

    public HexTile createHexTile(HexType hexType, int numberToken) {
        return new HexTile(hexType, numberToken);
    }
}
