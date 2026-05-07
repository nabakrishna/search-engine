package com.tinysearch;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * DocumentParser
 * ──────────────
 * Responsible for ONE job only: turn a raw .txt file on disk into a clean,
 * ordered list of tokens (words) that the Indexer can process.
 *
 * Processing pipeline (applied in order):
 *   1. Read the whole file as a UTF-8 string via Java NIO.
 *   2. Lowercase every character.
 *   3. Strip punctuation (keep only letters, digits, whitespace).
 *   4. Split on any whitespace run to produce tokens.
 *   5. Drop empty strings that may appear after splitting.
 *
 * Design notes:
 *   • Java NIO (Files.readString) is used instead of classic I/O for
 *     conciseness and to demonstrate the modern API.
 *   • The actual tokenisation pipeline is expressed as a single Stream
 *     chain so each step is composable and easy to extend later.
 *   • This class is stateless – all methods are static utilities.
 */
public class DocumentParser {

    /**
     * Regex that matches any character that is NOT a Unicode letter,
     * digit, or whitespace. We replace all such characters with a space
     * so that "word." and "word" both become the same token.
     */
    private static final String PUNCTUATION_PATTERN = "[^\\p{L}\\p{N}\\s]";

    // Prevent instantiation – this is a utility class.
    private DocumentParser() {}

    // -------------------------------------------------------------------------
    // Public API
    // -------------------------------------------------------------------------

    /**
     * Parses a single .txt file and returns an ordered list of clean tokens.
     *
     * @param filePath the path to the .txt file to parse
     * @return ordered token list (may be empty if the file has no content)
     * @throws IOException if the file cannot be read
     */
    public static List<String> parse(Path filePath) throws IOException {
        // Step 1 – Read the entire file into memory.
        //          Files.readString is available since Java 11 and handles
        //          charset detection; it defaults to UTF-8.
        String rawContent = Files.readString(filePath);

        // Steps 2-5 – Clean and tokenize using a Stream pipeline.
        return tokenize(rawContent);
    }

    // -------------------------------------------------------------------------
    // Package-private helpers (also useful for unit testing)
    // -------------------------------------------------------------------------

    /**
     * Converts a raw string into a clean, ordered list of tokens.
     * Exposed at package level so it can be tested independently.
     *
     * @param text any raw text string
     * @return ordered list of lowercase, punctuation-free tokens
     */
    static List<String> tokenize(String text) {
        return Arrays.stream(
                        text
                            // Step 2: lowercase
                            .toLowerCase()
                            // Step 3: remove punctuation (replace with space to
                            //         avoid merging "end-of-sentence" adjacent words)
                            .replaceAll(PUNCTUATION_PATTERN, " ")
                            // Step 4: split on any whitespace sequence
                            .split("\\s+")
                )
                // Step 5: drop blank tokens produced by leading/trailing spaces
                .filter(token -> !token.isBlank())
                .collect(Collectors.toList());
    }
}