package catan.pieces;

public class Settlement extends Building {

    @Override
    public int victoryPoints() {
        return 1;
    }

    @Override
    public int resourceYield() {
        return 1;
    }
}
