package catan.pieces;

public class City extends Building {

    @Override
    public int victoryPoints() {
        return 2;
    }

    @Override
    public int resourceYield() {
        return 2;
    }
}
