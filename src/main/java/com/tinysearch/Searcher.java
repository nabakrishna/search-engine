package com.tinysearch;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Searcher
 * ────────
 * Given a user query (one or more terms), looks up each term in the inverted
 * index and ranks matching documents using the classic TF-IDF formula.
 *
 * ═══════════════════════════════════════════════════════════════════════
 *  TF-IDF EXPLAINED
 * ═══════════════════════════════════════════════════════════════════════
 *
 *  TF (Term Frequency) – how important is this word IN the document?
 *  ─────────────────────────────────────────────────────────────────
 *  We use the "log-normalised" TF to dampen the effect of very frequent terms:
 *
 *      TF(t, d) = 1 + log₁₀(count of t in d)     if count > 0
 *               = 0                                otherwise
 *
 *  Raw counts are stored inside each Posting via positions.size().
 *
 *  IDF (Inverse Document Frequency) – how rare is this word across ALL docs?
 *  ─────────────────────────────────────────────────────────────────────────
 *  Rare words are more discriminating; common words ("the", "and") tell us
 *  little.  IDF penalises words that appear in many documents:
 *
 *      IDF(t) = log₁₀(N / df(t))
 *
 *  where:
 *    N     = total number of indexed documents
 *    df(t) = number of documents containing term t  (= postingList.size())
 *
 *  Combined score for a document and a query with multiple terms:
 *  ─────────────────────────────────────────────────────────────
 *      score(d, q) = Σ  TF(t, d) × IDF(t)   for each term t in query q
 *
 *  Documents are then sorted by this score descending.
 *
 * ═══════════════════════════════════════════════════════════════════════
 */
public class Searcher {

    // -------------------------------------------------------------------------
    // Dependencies (injected via constructor – easy to swap or mock)
    // -------------------------------------------------------------------------

    private final Map<String, List<Posting>> invertedIndex;
    private final Map<Integer, Path>         docIdToPath;
    private final int                        totalDocuments;

    // -------------------------------------------------------------------------
    // Constructor
    // -------------------------------------------------------------------------

    /**
     * @param indexer the fully-built Indexer; Searcher reads but never mutates it
     */
    public Searcher(Indexer indexer) {
        this.invertedIndex  = indexer.getInvertedIndex();
        this.docIdToPath    = indexer.getDocIdToPath();
        this.totalDocuments = indexer.getDocumentCount();
    }

    // -------------------------------------------------------------------------
    // Public API
    // -------------------------------------------------------------------------

    /**
     * Executes a free-text query and returns documents ranked by TF-IDF score.
     *
     * Multi-word queries are treated as an OR search: any document containing
     * at least one query term is included, and the scores for each matching
     * term are summed.
     *
     * @param query raw user input (may contain punctuation / mixed case)
     * @return ranked list of {@link SearchResult}, highest score first;
     *         empty list if no documents match
     */
    public List<SearchResult> search(String query) {
        // 1. Clean and tokenize the query the same way we cleaned documents.
        List<String> queryTerms = DocumentParser.tokenize(query);

        if (queryTerms.isEmpty()) {
            return Collections.emptyList();
        }

        // 2. Accumulate TF-IDF scores across all query terms.
        //    docId → cumulative score
        Map<Integer, Double> scores = new HashMap<>();

        for (String term : queryTerms) {
            List<Posting> postingList = invertedIndex.get(term);

            if (postingList == null || postingList.isEmpty()) {
                // Term not found in any document – skip.
                continue;
            }

            // IDF: log10( N / df )
            double idf = Math.log10((double) totalDocuments / postingList.size());

            // For each document that contains this term, compute TF and add.
            for (Posting posting : postingList) {
                // TF: 1 + log10(raw count)  – log-normalised to reduce impact
                //     of repeated terms.
                double tf = 1.0 + Math.log10(posting.getTermFrequency());

                double termScore = tf * idf;

                // Add to that document's running total (getOrDefault handles new entries).
                scores.merge(posting.getDocId(), termScore, Double::sum);
            }
        }

        // 3. Convert the score map into a sorted list of SearchResult objects.
        List<SearchResult> results = new ArrayList<>();

        for (Map.Entry<Integer, Double> entry : scores.entrySet()) {
            int    docId   = entry.getKey();
            double score   = entry.getValue();
            Path   docPath = docIdToPath.get(docId);

            results.add(new SearchResult(docId, docPath, score));
        }

        // Sort highest-score-first (SearchResult.compareTo is descending).
        Collections.sort(results);

        return results;
    }

    /**
     * Returns every term in the index whose posting list contains the given
     * docId – useful for debugging / exploring the index interactively.
     *
     * @param docId the document to inspect
     * @return list of terms that appear in that document
     */
    public List<String> getTermsForDocument(int docId) {
        List<String> terms = new ArrayList<>();
        for (Map.Entry<String, List<Posting>> entry : invertedIndex.entrySet()) {
            for (Posting p : entry.getValue()) {
                if (p.getDocId() == docId) {
                    terms.add(entry.getKey());
                    break;
                }
            }
        }
        Collections.sort(terms);
        return terms;
    }
}