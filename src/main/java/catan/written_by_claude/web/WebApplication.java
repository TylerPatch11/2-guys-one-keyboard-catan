/*
 * Starting point for the browser version: starts the local web server and prints the address.
 * Run with: ./gradlew runWeb   (optional: -Pport=9000)
 *
 * UI code in this file: written by Claude Fable 5.1, for UI purposes only.
 */
package catan.written_by_claude.web;

import java.io.IOException;
import java.util.Random;

import catan.Dice;
import catan.RandomDice;

public class WebApplication {
    private static final int DEFAULT_PORT = 8080;

    public static void main(String[] args) throws IOException {
        int port = DEFAULT_PORT;
        if (args.length > 0) {
            port = Integer.parseInt(args[0]);
        }
        Dice dice = new RandomDice(new Random());
        WebServer server = new WebServer(new GameSession(dice), port);
        server.start();
        System.out.println("Catan is running at http://localhost:" + server.getPort() + "/");
        System.out.println("Press Ctrl+C to stop.");
    }
}
