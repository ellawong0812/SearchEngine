package Search_Engine;

import jdbm.htree.HTree;
import org.junit.Test;
import org.htmlparser.util.ParserException;
import org.junit.jupiter.api.BeforeAll;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.Assert.*;

public class Test_SearchEngine {

    static QueryParser queryParser;
    static SearchEngine searchEngine;

    @BeforeAll
    public static void setUp() throws ParserException, IOException {
        System.out.println("Setting up the test environment...");

        searchEngine = SearchEngine.getSearchEngine();
        assertNotNull(searchEngine);
    }

    @Test
    public void testSE() throws IOException, ParserException {

        long startTime = System.nanoTime();

        QueryParser queryParser = QueryParser.getQueryParser();

        long endTime = System.nanoTime();
        long duration = endTime - startTime;
        double durationInMinutes = duration / 1_000_000_000.0 / 60.0;
        System.out.println("Setup time in minutes: " + durationInMinutes);

        startTime = System.nanoTime();

        queryParser.setQuery("hkust and \"computer science\"");
        queryParser.matchAndDisplay();

        endTime = System.nanoTime();
        duration = endTime - startTime;
        double durationInSeconds = duration / 1_000_000_000.0;
        System.out.println("Query time in seconds: " + durationInSeconds);

    }

    @Test
    public void testPhraseQueryWithNonExistentWords() throws IOException, ParserException {
        searchEngine = SearchEngine.getSearchEngine();
        assertNotNull(searchEngine);

        Vector<String> query = new Vector<>();
        query.add("nonexistent phrase");

        searchEngine.setQuery(query);

        ConcurrentHashMap<Integer, HashMap<String, Double>> bodyTermWeightTable = searchEngine.getBodyTermWeightTable();
        assertNotNull(bodyTermWeightTable);

        for (HashMap<String, Double> termWeights : bodyTermWeightTable.values()) {
            assertTrue(termWeights.containsKey("nonexistent phrase"));
            assertEquals(0.0, termWeights.get("nonexistent phrase"), 0.0);
        }
    }

    @Test
    public void testWordQueryWithNonExistentWord() throws IOException, ParserException {
        searchEngine = SearchEngine.getSearchEngine();
        assertNotNull(searchEngine);

        Vector<String> query = new Vector<>();
        query.add("nonexistent");

        searchEngine.setQuery(query);

        ConcurrentHashMap<Integer, HashMap<String, Double>> bodyTermWeightTable = searchEngine.getBodyTermWeightTable();
        assertNotNull(bodyTermWeightTable);

        for (HashMap<String, Double> termWeights : bodyTermWeightTable.values()) {
            assertTrue(termWeights.containsKey("nonexistent"));
            assertEquals(0.0, termWeights.get("nonexistent"), 0.0);
        }
    }


    @Test
    public void testSearchEngineInitialization() throws IOException, ParserException {
        SearchEngine searchEngine = SearchEngine.getSearchEngine();
        assertNotNull(searchEngine);
        assertNotNull(searchEngine.getURLTable());
        assertNotNull(searchEngine.getDocTable());
        assertNotNull(searchEngine.getPCRelation());
    }

    @Test
    public void testPageRankCalculation() throws IOException, ParserException {
        SearchEngine searchEngine = SearchEngine.getSearchEngine();
        assertNotNull(searchEngine);

        HTree pcRelation = searchEngine.getPCRelation();
        assertNotNull(pcRelation);

        // Verify that PageRank scores are not null or NaN
        searchEngine.fillPageRankScoreTable(100, 0.85);
        ConcurrentHashMap<Integer, Double> pageRankScores = searchEngine.scoreTablePageRank;
        assertNotNull(pageRankScores);

        for (Double score : pageRankScores.values()) {
            assertNotNull(score);
            assertFalse(score.isNaN());
        }
    }

    @Test
    public void testQueryProcessing() throws IOException, ParserException {
        SearchEngine searchEngine = SearchEngine.getSearchEngine();
        assertNotNull(searchEngine);

        Vector<String> query = new Vector<>();
        query.add("computer");
        query.add("science");

        searchEngine.setQuery(query);

        LinkedHashMap<Integer, Double> results = searchEngine.getSortedScoreTableSimilarity();
        assertNotNull(results);
        assertFalse(results.isEmpty());

        // Verify that scores are sorted in descending order
        Double previousScore = Double.MAX_VALUE;
        for (Double score : results.values()) {
            assertTrue(score <= previousScore);
            previousScore = score;
        }
    }

    @Test
    public void testFinalScoreCalculation() throws IOException, ParserException {
        SearchEngine searchEngine = SearchEngine.getSearchEngine();
        assertNotNull(searchEngine);

        Vector<String> query = new Vector<>();
        query.add("hkust");
        query.add("computer");

        searchEngine.setQuery(query);

        ConcurrentHashMap<Integer, Double> finalScores = searchEngine.scoreTableSimilarity;
        assertNotNull(finalScores);
        assertFalse(finalScores.isEmpty());

        // Verify that scores are normalized and non-negative
        for (Double score : finalScores.values()) {
            assertTrue(score >= 0.0);
        }
    }

    @Test
    public void testGetTopElements() throws IOException, ParserException {
        SearchEngine searchEngine = SearchEngine.getSearchEngine();
        assertNotNull(searchEngine);

        // Test with an empty score table
        searchEngine.scoreTableSimilarity = new ConcurrentHashMap<>();
        LinkedHashMap<Integer, Double> topElements = searchEngine.getTopElements(5);
        assertNotNull(topElements);
        assertTrue(topElements.isEmpty());

        // Test with fewer elements than n
        searchEngine.scoreTableSimilarity.put(1, 0.5);
        searchEngine.scoreTableSimilarity.put(2, 0.8);
        topElements = searchEngine.getTopElements(5);
        assertNotNull(topElements);
        assertEquals(2, topElements.size());

        // Test with exactly n elements
        searchEngine.scoreTableSimilarity.put(3, 0.9);
        topElements = searchEngine.getTopElements(3);
        assertNotNull(topElements);
        assertEquals(3, topElements.size());
    }

    @Test
    public void testGetAllIndexedKeywords() throws IOException, ParserException {
        SearchEngine searchEngine = SearchEngine.getSearchEngine();
        assertNotNull(searchEngine);

        Set<String> keywords = searchEngine.getAllIndexedKeywords();
        assertNotNull(keywords);

        // Verify the keywords
        for (String keyword : keywords) {
            assertNotNull(keyword);
            assertFalse(keyword.isEmpty());
        }
    }

    @Test
    public void testGetTopKeywords() throws IOException, ParserException {
        SearchEngine searchEngine = SearchEngine.getSearchEngine();
        assertNotNull(searchEngine);

        Integer docID = 1; // Replace with a valid document ID
        Map<String, Integer> topKeywords = searchEngine.getTopKeywords(docID);
        assertNotNull(topKeywords);

        // Verify the top keywords
        for (Map.Entry<String, Integer> entry : topKeywords.entrySet()) {
            assertNotNull(entry.getKey());
            assertTrue(entry.getValue() > 0);
        }
    }

    @Test
    public void testGetParentLinks() throws IOException, ParserException {
        SearchEngine searchEngine = SearchEngine.getSearchEngine();
        assertNotNull(searchEngine);

        Integer docID = 1; // Replace with a valid document ID
        Vector<String> parentLinks = searchEngine.getParentLinks(docID);
        assertNotNull(parentLinks);

        // Verify the parent links
        for (String link : parentLinks) {
            assertNotNull(link);
            assertFalse(link.isEmpty());
        }
    }

    @Test
    public void testGetChildLinks() throws IOException, ParserException {
        SearchEngine searchEngine = SearchEngine.getSearchEngine();
        assertNotNull(searchEngine);

        Integer docID = 1; // Replace with a valid document ID
        Vector<String> childLinks = searchEngine.getChildLinks(docID);
        assertNotNull(childLinks);

        // Verify the child links
        for (String link : childLinks) {
            assertNotNull(link);
            assertFalse(link.isEmpty());
        }
    }
}
