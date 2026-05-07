package com.tinysearch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents a single "posting" in the inverted index.
 *
 * A Posting records:
 *   - Which document (by ID) contains a given term.
 *   - The exact positions (word offsets, 0-based) where the term appears.
 *
 * Example: if "java" appears at positions 3 and 17 in document 2,
 * there will be one Posting with docId=2 and positions=[3, 17].
 */
public class Posting implements Comparable<Posting> {

    /** The unique numeric ID of the document this posting belongs to. */
    private final int docId;

    /**
     * The list of word-offset positions where the term appears in this document.
     * Positions are 0-based indices within the tokenized word stream.
     */
    private final List<Integer> positions;

    // -------------------------------------------------------------------------
    // Constructor
    // -------------------------------------------------------------------------

    public Posting(int docId) {
        this.docId = docId;
        this.positions = new ArrayList<>();
    }

    // -------------------------------------------------------------------------
    // Mutation
    // -------------------------------------------------------------------------

    /**
     * Records a new occurrence of the term at the given word position.
     *
     * @param position 0-based word offset within the document
     */
    public void addPosition(int position) {
        positions.add(position);
    }

    // -------------------------------------------------------------------------
    // Query helpers
    // -------------------------------------------------------------------------

    /** @return the document ID this posting refers to */
    public int getDocId() {
        return docId;
    }

    /**
     * @return an unmodifiable view of the word positions list,
     *         in the order they were added (i.e., document order)
     */
    public List<Integer> getPositions() {
        return Collections.unmodifiableList(positions);
    }

    /**
     * Term Frequency (TF): how many times the term appears in this document.
     * This is simply the size of the positions list.
     *
     * @return raw term count (>= 1 for any posting that exists)
     */
    public int getTermFrequency() {
        return positions.size();
    }

    // -------------------------------------------------------------------------
    // Comparable – natural order by docId (used when sorting result lists)
    // -------------------------------------------------------------------------

    @Override
    public int compareTo(Posting other) {
        return Integer.compare(this.docId, other.docId);
    }

    // -------------------------------------------------------------------------
    // Object overrides
    // -------------------------------------------------------------------------

    @Override
    public String toString() {
        return String.format("Posting{docId=%d, tf=%d, positions=%s}",
                docId, getTermFrequency(), positions);
    }
}