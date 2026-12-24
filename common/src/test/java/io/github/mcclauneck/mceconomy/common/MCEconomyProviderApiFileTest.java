package io.github.mcclauneck.mceconomy.common;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertFalse;

/** Keeps {@link MCEconomyProvider} an API file: work belongs in the class it calls. */
class MCEconomyProviderApiFileTest {

    private static final Pattern WORK = Pattern.compile(
            "for \\(|while \\(|\\.stream\\(\\)|synchronized|new Thread|static[^;(=]*\\binstance\\b");

    @Test
    void holdsNoLogic() throws IOException {
        String source = Files.readString(Path.of(
                "src/main/java/io/github/mcclauneck/mceconomy/common/MCEconomyProvider.java"));
        WORK.matcher(source).results().findFirst().ifPresent(found ->
                assertFalse(true, "Move this out of the provider: " + found.group()));
    }
}
