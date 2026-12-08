package com.library.app;

import com.library.exception.LibraryException;
import java.io.PrintStream;
import java.util.Scanner;

/** Only job: talk to the console (prompt, read text, read a number, print). No menu or business logic. */
public class ConsoleIO {
    private final Scanner in;
    private final PrintStream out;
    private final boolean echoInput;

    /**
     * @param echoInput when input comes from a file/pipe, print what was "typed" so a transcript is readable
     */
    public ConsoleIO(Scanner in, PrintStream out, boolean echoInput) {
        this.in = in;
        this.out = out;
        this.echoInput = echoInput;
    }

    public void println(String text) {
        out.println(text);
    }

    /** Returns the typed line, or null when the input has ended. */
    public String readLine(String prompt) {
        out.print(prompt);
        out.flush();
        String line = in.hasNextLine() ? in.nextLine() : null;
        if (echoInput && line != null) {
            out.println(line);
        }
        return line;
    }

    /** Keeps asking until the user types a whole number. */
    public int readInt(String prompt) {
        while (true) {
            String line = readLine(prompt);
            if (line == null) {
                throw new LibraryException("Input ended unexpectedly");
            }
            try {
                return Integer.parseInt(line.trim());
            } catch (NumberFormatException e) {
                out.println("Please enter a whole number.");
            }
        }
    }
}
