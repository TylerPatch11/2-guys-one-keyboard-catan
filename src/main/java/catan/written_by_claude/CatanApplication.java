/*
 * Starting point of the program: creates the dice and starts the console game.
 *
 * UI code in this file: written by Claude Fable 5.2, for UI purposes only.
 * This header comment: written by Claude Sonnet 5.5.
 */
package catan.written_by_claude;

import java.util.Random;

import catan.Dice;
import catan.RandomDice;

public class CatanApplication {

    public static void main(String[] args) {
        Dice dice = new RandomDice(new Random());
        ConsoleController controller = new ConsoleController(System.in, System.out, dice);
        controller.run();
    }
}
