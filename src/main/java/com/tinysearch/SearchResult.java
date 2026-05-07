package com.tinysearch;

import java.nio.file.Path;

/**
 * SearchResult
 * ────────────
 * An immutable value object that bundles everything the CLI needs to display
 * an immutable value object that bundles everything the CLI need to display
 * a single ranked result: the doc path , its numeric id and its TF-IDF score
 *
 * implement comparable so a List<SearchResult> can be sorted highest-score-first with a single Collections.sort() call
 */
public class SearchResult implements Comparable<SearchResult> {

    private final int    docId;
    private final Path   docPath;
    private final double score;

    // -------------------------------------------------------------------------
    // constructor
    // -------------------------------------------------------------------------

    public SearchResult(int docId, Path docPath, double score) {
        this.docId   = docId;
        this.docPath = docPath;
        this.score   = score;
    }

    // -------------------------------------------------------------------------
    // accessors
    // -------------------------------------------------------------------------

    public int    getDocId()   { return docId;   }
    public Path   getDocPath() { return docPath; }
    public double getScore()   { return score;   }

    // -------------------------------------------------------------------------
    // Comparable – highest score first (reversed natural double order)
    // -------------------------------------------------------------------------

    @Override
    public int compareTo(SearchResult other) {
        // Negate so that Collections.sort() produces descending order.
        return Double.compare(other.score, this.score);
    }

    // -------------------------------------------------------------------------
    // Object overrides
    // -------------------------------------------------------------------------

    @Override
    public String toString() {
        return String.format("SearchResult{docId=%d, score=%.4f, file=%s}",
                docId, score, docPath.getFileName());
    }
}