package catan.turns;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import catan.Dice;
import catan.Game;
import catan.GameBuilder;

class TurnServiceTest {



    @Test 
    void testingDiceWhenAlwaysEight(){
        Game game = new GameBuilder().addPlayer("Alice").addPlayer("Bob").addPlayer("Cara").build();
        Dice alwaysEight = () -> 8;
        TurnService turns = new TurnService(game, alwaysEight);
        assertEquals(8, turns.rollDice());
    }

}
