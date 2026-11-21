package catan.cards;

import catan.Player;
import catan.board.Robber;
import catan.turns.TurnService;
import catan.board.HexTile;

class Knight implements DevelopmentCardEffect {
    public void playDevelopmentCard(TurnService turns, PlayerChoices choices){
        HexTile hex = choices.chooseRobberHex();
        turns.moveRobber(hex, choices.chooseVictim(hex));
    }
}
