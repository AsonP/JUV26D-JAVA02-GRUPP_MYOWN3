package se.grupp.nosqlsok;

import se.grupp.nosqlsok.cli.CommandHandler;

public class Main {

    public static void main(String[] args) {

        CommandHandler commandHandler =
                new CommandHandler();

        commandHandler.start();
    }
}