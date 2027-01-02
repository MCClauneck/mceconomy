package io.github.mcclauneck.mceconomy.bukkit.commands;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Tells the sender what a money order answered, or why it was refused. */
final class CommandAnswers {

    private CommandAnswers() {
    }

    static void send(CommandSender sender, Logger logger, Supplier<CompletableFuture<String>> order) {
        CompletableFuture<String> answer;
        try {
            answer = order.get();
        } catch (RuntimeException e) {
            answer = CompletableFuture.failedFuture(e);
        }
        answer.whenComplete((text, failure) -> {
            Throwable cause = failure instanceof CompletionException ? failure.getCause() : failure;
            if (cause == null) {
                text.lines().forEach(line -> sender.sendMessage(ChatColor.GREEN + line));
            } else if (cause instanceof IllegalArgumentException) {
                sender.sendMessage(ChatColor.RED + cause.getMessage());
            } else {
                logger.log(Level.SEVERE, "A money command failed", cause);
                sender.sendMessage(ChatColor.RED + "It did not work. Try again later.");
            }
        });
    }
}
