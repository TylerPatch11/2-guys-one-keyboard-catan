package catan;

import java.util.Random;

public class RandomDice implements Dice {
    
    private final Random random;

    public RandomDice(Random random){
        this.random = random;
    }
    
    @Override
    public int roll(){
        int diceOne = random.nextInt(6) + 1;
        int diceTwo = random.nextInt(6) + 1;
        return diceOne + diceTwo;
    }
  
}
