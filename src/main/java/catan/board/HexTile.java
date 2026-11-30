package catan.board;

import java.util.Objects;

public class HexTile {
    private final HexType hexType;
    private final int numberToken;

    public HexTile(HexType hexType, int numberToken) {
        validate(hexType, numberToken);
        this.hexType = hexType;
        this.numberToken = numberToken;
    }

    static void validate(HexType hexType, int numberToken) {
        Objects.requireNonNull(hexType);
        if (hexType == HexType.DESERT) {
            if (numberToken != 0) {
                throw new IllegalArgumentException("The desert has no number token");
            }
        } else if (numberToken < 2 || numberToken > 12 || numberToken == 7) {
            throw new IllegalArgumentException("A producing tile needs a number from 2 to 12, excluding 7");
        }
    }

    public HexType getHexType() {
        return hexType;
    }

    public int getNumberToken() {
        return numberToken;
    }
    
}
