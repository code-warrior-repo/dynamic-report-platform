package com.reportportal.auth;

import java.io.Console;
import java.util.Arrays;

/** Run in an interactive terminal. Never accepts passwords as arguments. */
public final class PasswordHashGenerator {
    private PasswordHashGenerator() {}

    public static void main(String[] args) {
        Console console = System.console();
        if (args.length != 0 || console == null) {
            System.err.println("Run without arguments in an interactive terminal.");
            System.exit(1);
            return;
        }
        char[] password = null;
        char[] confirmation = null;
        try {
            password = console.readPassword("Password: ");
            if (password == null || password.length < 16 || password.length > 1024) {
                throw new IllegalArgumentException("Use 16 to 1024 characters.");
            }
            confirmation = console.readPassword("Confirm password: ");
            if (!Arrays.equals(password, confirmation)) {
                throw new IllegalArgumentException("Passwords differ.");
            }
            console.printf("%s%n", PasswordHasher.hash(password));
        } catch (IllegalArgumentException e) {
            System.err.println(e.getMessage());
            System.exit(1);
        } finally {
            if (password != null) Arrays.fill(password, '\0');
            if (confirmation != null) Arrays.fill(confirmation, '\0');
        }
    }
}
