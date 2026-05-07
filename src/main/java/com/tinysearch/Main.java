package com.tinysearch;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Main – Entry point for the Tiny Search Engine
 * ──────────────────────────────────────────────
 * Usage:
 *   java -cp out com.tinysearch.Main [path/to/docs/folder]
 *
 * If no argument is given, the engine defaults to a folder called "docs/"
 * in the current working directory.
 *
 * Interactive commands (once the engine is running):
 *   <any words>   – search for those terms and print ranked results
 *   :inspect <id> – show all terms indexed for document <id>
 *   :stats        – print index statistics
 *   :help         – display help text
 *   :quit         – exit
 */
public class Main {

    // ANSI colour codes (gracefully ignored by terminals that don't support them)
    private static final String RESET  = "\u001B[0m";
    private static final String BOLD   = "\u001B[1m";
    private static final String CYAN   = "\u001B[36m";
    private static final String GREEN  = "\u001B[32m";
    private static final String YELLOW = "\u001B[33m";
    private static final String RED    = "\u001B[31m";
    private static final String DIM    = "\u001B[2m";

    public static void main(String[] args) throws IOException {

        // ── 1. Determine the documents folder ────────────────────────────────
        String folderArg = (args.length > 0) ? args[0] : "docs";
        Path   docsDir   = Paths.get(folderArg);

        if (!Files.isDirectory(docsDir)) {
            System.err.println(RED + "[ERROR] Not a valid directory: " + docsDir.toAbsolutePath() + RESET);
            System.err.println("       Create a 'docs/' folder with .txt files and try again.");
            System.exit(1);
        }

        // ── 2. Build the index ────────────────────────────────────────────────
        printBanner();
        System.out.println(DIM + "Indexing documents in: " + docsDir.toAbsolutePath() + RESET);
        System.out.println();

        Indexer indexer = new Indexer();
        indexer.buildIndex(docsDir);

        if (indexer.getDocumentCount() == 0) {
            System.err.println(RED + "[ERROR] No .txt files found in: " + docsDir.toAbsolutePath() + RESET);
            System.exit(1);
        }

        // ── 3. Create the searcher ────────────────────────────────────────────
        Searcher searcher = new Searcher(indexer);

        // ── 4. Interactive search loop ────────────────────────────────────────
        System.out.println();
        System.out.println(CYAN + BOLD + "Index ready." + RESET
                + "  Type a query, or " + DIM + ":help" + RESET + " for commands.\n");

        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.print(BOLD + CYAN + "search> " + RESET);

            if (!scanner.hasNextLine()) break;   // EOF (e.g. piped input)
            String input = scanner.nextLine().trim();

            if (input.isEmpty()) continue;

            // ── Special commands ──────────────────────────────────────────────
            if (input.equalsIgnoreCase(":quit") || input.equalsIgnoreCase(":exit")) {
                System.out.println(DIM + "Goodbye." + RESET);
                break;

            } else if (input.equalsIgnoreCase(":help")) {
                printHelp();

            } else if (input.equalsIgnoreCase(":stats")) {
                printStats(indexer);

            } else if (input.toLowerCase().startsWith(":inspect ")) {
                handleInspect(input, indexer, searcher);

            } else {
                // ── Regular search ────────────────────────────────────────────
                handleSearch(input, searcher);
            }

            System.out.println();
        }

        scanner.close();
    }

    // -------------------------------------------------------------------------
    // Command handlers
    // -------------------------------------------------------------------------

    private static void handleSearch(String query, Searcher searcher) {
        long startNs = System.nanoTime();
        List<SearchResult> results = searcher.search(query);
        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000;

        if (results.isEmpty()) {
            System.out.println(YELLOW + "No documents matched: \"" + query + "\"" + RESET);
            return;
        }

        System.out.printf(DIM + "Found %d result(s) in %d ms%n" + RESET,
                results.size(), elapsedMs);
        System.out.println();

        // Print ranked results table
        System.out.printf("  %-5s  %-8s  %-10s  %s%n",
                "Rank", "DocID", "TF-IDF", "File");
        System.out.println("  " + "─".repeat(60));

        int rank = 1;
        for (SearchResult result : results) {
            System.out.printf("  %-5d  %-8d  %-10.4f  %s%s%s%n",
                    rank++,
                    result.getDocId(),
                    result.getScore(),
                    GREEN,
                    result.getDocPath().getFileName(),
                    RESET);
        }
    }

    private static void handleInspect(String input, Indexer indexer, Searcher searcher) {
        String[] parts = input.split("\\s+", 2);
        if (parts.length < 2) {
            System.out.println(RED + "Usage: :inspect <docId>" + RESET);
            return;
        }
        try {
            int docId = Integer.parseInt(parts[1].trim());
            Path path = indexer.getDocIdToPath().get(docId);
            if (path == null) {
                System.out.println(RED + "Unknown docId: " + docId + RESET);
                return;
            }
            List<String> terms = searcher.getTermsForDocument(docId);
            System.out.printf("Document %d: %s%n", docId, path.toAbsolutePath());
            System.out.printf("Unique terms: %d%n", terms.size());
            System.out.println(DIM + String.join(", ", terms) + RESET);
        } catch (NumberFormatException e) {
            System.out.println(RED + "Invalid docId – must be an integer." + RESET);
        }
    }

    // -------------------------------------------------------------------------
    // Display helpers
    // -------------------------------------------------------------------------

    private static void printBanner() {
        System.out.println(CYAN + BOLD);
        System.out.println("╔══════════════════════════════════════════╗");
        System.out.println("║        TINY SEARCH ENGINE  v1.0          ║");
        System.out.println("║   Inverted Index  •  TF-IDF Ranking      ║");
        System.out.println("╚══════════════════════════════════════════╝");
        System.out.println(RESET);
    }

    private static void printHelp() {
        System.out.println(BOLD + "Commands:" + RESET);
        System.out.println("  " + CYAN + "<query>" + RESET
                + "           – search (multi-word queries are OR-combined)");
        System.out.println("  " + CYAN + ":inspect <id>" + RESET
                + "     – list all indexed terms for document <id>");
        System.out.println("  " + CYAN + ":stats" + RESET
                + "            – show index statistics");
        System.out.println("  " + CYAN + ":help" + RESET
                + "             – show this message");
        System.out.println("  " + CYAN + ":quit" + RESET
                + "             – exit the engine");
    }

    private static void printStats(Indexer indexer) {
        System.out.println(BOLD + "Index Statistics" + RESET);
        System.out.println("  Documents indexed : " + indexer.getDocumentCount());
        System.out.println("  Unique terms      : " + indexer.getInvertedIndex().size());
        System.out.println();
        System.out.println("  " + BOLD + "Doc ID → File" + RESET);
        indexer.getDocIdToPath().entrySet().stream()
               .sorted(Map.Entry.comparingByKey())
               .forEach(e -> System.out.printf("    [%3d]  %s%n",
                       e.getKey(), e.getValue().toAbsolutePath()));
    }
}