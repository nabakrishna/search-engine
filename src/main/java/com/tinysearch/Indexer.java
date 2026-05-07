package com.tinysearch;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Indexer
 * ───────
 * Crawls a directory of .txt files, delegates tokenisation to
 * {@link DocumentParser}, and builds two key data structures:
 *
 *   invertedIndex  –  HashMap<term, List<Posting>>
 *                     The core index mapping each word to every
 *                     document it appears in, plus exact positions.
 *
 *   docIdToPath    –  HashMap<int, Path>
 *                     Maps the internal numeric document ID back to the
 *                     original file path so results can display filenames.
 *
 * TF-IDF note
 * ───────────
 * Term Frequency (TF) is implicitly stored inside each Posting via its
 * positions list (positions.size() == term count in that document).
 *
 * Inverse Document Frequency (IDF) requires knowing the total number of
 * documents (N) and how many contain a given term (df).  Both are
 * available after indexing:
 *   • N   = docIdToPath.size()
 *   • df  = invertedIndex.get(term).size()
 */
public class Indexer {

    // -------------------------------------------------------------------------
    // Internal state – populated by buildIndex()
    // -------------------------------------------------------------------------

    /** term → list of postings (one posting per document that contains the term) */
    private final Map<String, List<Posting>> invertedIndex = new HashMap<>();

    /** docId → file path, so we can display human-readable filenames in results */
    private final Map<Integer, Path> docIdToPath = new HashMap<>();

    /** Auto-incrementing counter; assigned to each new document encountered */
    private int nextDocId = 0;

    // -------------------------------------------------------------------------
    // Public API
    // -------------------------------------------------------------------------

    /**
     * Crawls {@code directory} for .txt files, parses each one, and builds
     * the inverted index.  Files are processed in the order they are returned
     * by the file system (typically alphabetical on most OSes).
     *
     * @param directory path to a folder containing .txt files
     * @throws IOException if the directory cannot be read
     */
    public void buildIndex(Path directory) throws IOException {
        System.out.println("[Indexer] Scanning directory: " + directory.toAbsolutePath());

        // Use Java NIO Files.walk to lazily stream all entries under directory.
        // We filter down to regular .txt files only and process each one.
        try (Stream<Path> paths = Files.walk(directory)) {
            paths
                .filter(Files::isRegularFile)
                .filter(p -> p.toString().endsWith(".txt"))
                .sorted()                         // deterministic ordering
                .forEach(this::indexFile);        // method reference to private helper
        }

        System.out.printf("[Indexer] Done. Indexed %d document(s), %d unique term(s).%n",
                docIdToPath.size(), invertedIndex.size());
    }

    // -------------------------------------------------------------------------
    // Read-only accessors (used by Searcher)
    // -------------------------------------------------------------------------

    /**
     * @return the fully built inverted index (unmodifiable view)
     */
    public Map<String, List<Posting>> getInvertedIndex() {
        return Collections.unmodifiableMap(invertedIndex);
    }

    /**
     * @return mapping from numeric document IDs to file paths (unmodifiable)
     */
    public Map<Integer, Path> getDocIdToPath() {
        return Collections.unmodifiableMap(docIdToPath);
    }

    /**
     * Convenience: total number of indexed documents.
     * Required by the TF-IDF formula as the corpus size N.
     */
    public int getDocumentCount() {
        return docIdToPath.size();
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    /**
     * Indexes a single file: assigns it a docId, parses its tokens, then
     * records every token's position in the inverted index.
     *
     * @param filePath path to the .txt file
     */
    private void indexFile(Path filePath) {
        int docId = nextDocId++;
        docIdToPath.put(docId, filePath);

        System.out.printf("  [doc %3d] %s%n", docId, filePath.getFileName());

        List<String> tokens;
        try {
            tokens = DocumentParser.parse(filePath);
        } catch (IOException e) {
            System.err.println("  [WARN] Could not read file: " + filePath + " – " + e.getMessage());
            return;
        }

        // Walk through each token and record its position in the index.
        for (int position = 0; position < tokens.size(); position++) {
            String term = tokens.get(position);
            addToIndex(term, docId, position);
        }
    }

    /**
     * Adds a single (term, docId, position) triple to the inverted index.
     *
     * Algorithm:
     *   • Look up (or create) the posting list for {@code term}.
     *   • Find the Posting whose docId matches; if none exists, create one.
     *   • Append the position to that Posting.
     *
     * We use a simple linear scan to find an existing Posting because the
     * posting list for any given term is usually very short, and this keeps
     * the code readable without a secondary HashMap layer.
     *
     * @param term     the cleaned, lowercase token
     * @param docId    the document it came from
     * @param position the 0-based word offset within that document
     */
    private void addToIndex(String term, int docId, int position) {
        // Get or create the posting list for this term.
        List<Posting> postingList = invertedIndex.computeIfAbsent(term, k -> new ArrayList<>());

        // Search for an existing Posting for this document.
        Posting posting = null;
        for (Posting p : postingList) {
            if (p.getDocId() == docId) {
                posting = p;
                break;
            }
        }

        // If no Posting exists yet for this (term, doc) pair, create one.
        if (posting == null) {
            posting = new Posting(docId);
            postingList.add(posting);
        }

        // Record the position of this occurrence.
        posting.addPosition(position);
    }
}