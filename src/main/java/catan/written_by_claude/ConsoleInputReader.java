/*
 * Reads what the players type and asks again until the answer is usable.
 *
 * UI code in this file: written by Claude Fable 5.2, for UI purposes only.
 * This header comment: written by Claude Sonnet 5.5.
 */
package catan.written_by_claude;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;

public class ConsoleInputReader {

    public static class InputClosedException extends RuntimeException {
        public InputClosedException() {
            super("Input closed");
        }
    }

    private final BufferedReader reader;
    private final PrintStream out;

    public ConsoleInputReader(InputStream in, PrintStream out) {
        this.reader = new BufferedReader(new InputStreamReader(in));
        this.out = out;
    }

    public String readLine(String prompt) {
        out.print(prompt + " ");
        out.flush();
        String line;
        try {
            line = reader.readLine();
        } catch (IOException e) {
            throw new InputClosedException();
        }
        if (line == null) {
            throw new InputClosedException();
        }
        return line.trim();
    }

    public String readNonBlank(String prompt) {
        while (true) {
            String line = readLine(prompt);
            if (!line.isEmpty()) {
                return line;
            }
            out.println("Please type something.");
        }
    }

    public int readInt(String prompt, int min, int max) {
        while (true) {
            String line = readLine(prompt + " (" + min + "-" + max + "):");
            try {
                int value = Integer.parseInt(line);
                if (value >= min && value <= max) {
                    return value;
                }
            } catch (NumberFormatException notANumber) {
            }
            out.println("Please enter a number from " + min + " to " + max + ".");
        }
    }
}
