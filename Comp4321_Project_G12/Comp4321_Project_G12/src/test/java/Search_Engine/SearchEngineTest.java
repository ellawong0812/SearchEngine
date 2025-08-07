package Search_Engine;

import org.htmlparser.util.ParserException;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static Search_Engine.Test_SearchEngine.queryParser;
import static org.junit.jupiter.api.Assertions.*;

public class SearchEngineTest {

    private static SearchEngine searchEngine;

    @BeforeAll
    public static void setUp() throws IOException, ParserException {
        searchEngine = SearchEngine.getSearchEngine();
    }

    @Test
    public void testPageRank() throws IOException {
        // Get the PageRank scores
        Map<Integer, Double> pageRankScores = searchEngine.getScoreTablePageRank();

        // Validate that Page1 has the highest PageRank
        double page1Rank = pageRankScores.get(0); // Assuming docID 1 is for Page1.html
        double page2Rank = pageRankScores.get(1); // Assuming docID 2 is for Page2.html
        double page3Rank = pageRankScores.get(2); // Assuming docID 3 is for Page3.html

        System.out.println(page1Rank);
        System.out.println(page2Rank);
        System.out.println(page3Rank);

        assertTrue(page1Rank > page2Rank);
        assertTrue(page1Rank > page3Rank);
    }

    @Test
    public void testSimilarityBodyScores() throws IOException, ParserException {
        queryParser = QueryParser.getQueryParser();
        queryParser.setQuery("TF-IDF PageRank");
        queryParser.matchAndDisplay();


        Map<Integer, Double> scoreTableSimilarityBody = searchEngine.getScoreTableSimilarityBody();

        System.out.println(scoreTableSimilarityBody.get(0));
        System.out.println(scoreTableSimilarityBody.get(1));
        System.out.println(scoreTableSimilarityBody.get(2));

        assertTrue(1-scoreTableSimilarityBody.get(0)<0.0001);
        assertTrue(1-scoreTableSimilarityBody.get(1)>0.25);
        assertTrue(1-scoreTableSimilarityBody.get(2)>0.25);





    }

    @Test
    public void testSimilarityTitleScores() throws IOException, ParserException {
        queryParser = QueryParser.getQueryParser();
        queryParser.setQuery("hello");
        queryParser.matchAndDisplay();
        Map<Integer, Double> scoreTableSimilarityTitle = searchEngine.getScoreTableSimilarityTitle();
        assertTrue(1-scoreTableSimilarityTitle.get(0)<0.0001);
        assertTrue(scoreTableSimilarityTitle.get(1)<0.0001);
        assertTrue(scoreTableSimilarityTitle.get(2)<0.0001);
        System.out.println(scoreTableSimilarityTitle.get(0));
        System.out.println(scoreTableSimilarityTitle.get(1));
        System.out.println(scoreTableSimilarityTitle.get(2));

    }

    @Test
    public void testPhaseSearch() throws IOException, ParserException {
        queryParser = QueryParser.getQueryParser();
        queryParser.setQuery("\"analysis algorithms\"");
        queryParser.matchAndDisplay();
        Map<Integer, Double> scoreTableSimilarityBody = searchEngine.getScoreTableSimilarityBody();

        assertTrue(1-scoreTableSimilarityBody.get(0)>0.99);
        assertTrue(1-scoreTableSimilarityBody.get(1)>0.99);
        assertTrue(1-scoreTableSimilarityBody.get(2)<0.0001);
    }

    @Test
    public void testFinalScore() throws IOException, ParserException {
        queryParser = QueryParser.getQueryParser();
        queryParser.setQuery("\"analysis algorithms\" hello");
        queryParser.matchAndDisplay();

        Map<Integer, Double> pageRankScores = searchEngine.getScoreTablePageRank();
        double page1Rank = pageRankScores.get(0); // Assuming docID 1 is for Page1.html
        double page2Rank = pageRankScores.get(1); // Assuming docID 2 is for Page2.html
        double page3Rank = pageRankScores.get(2); // Assuming docID 3 is for Page3.html



        Map<Integer, Double> scoreTableSimilarityBody = searchEngine.getScoreTableSimilarityBody();
        System.out.println(scoreTableSimilarityBody.get(2));
        assertTrue(1-scoreTableSimilarityBody.get(0)>0.99);
        assertTrue(1-scoreTableSimilarityBody.get(1)>0.99);
        assertTrue(1-scoreTableSimilarityBody.get(2)<0.3);



        Map<Integer, Double> scoreTableSimilarityTitle = searchEngine.getScoreTableSimilarityTitle();
        assertTrue(1-scoreTableSimilarityTitle.get(0)<0.3);
        assertTrue(scoreTableSimilarityTitle.get(1)<0.0001);
        assertTrue(scoreTableSimilarityTitle.get(2)<0.0001);

        double page1_final_score = scoreTableSimilarityTitle.get(0)/scoreTableSimilarityTitle.get(0)*1.5 + page1Rank*0.75;
        double page2_final_score = 0;
        double page3_final_score = scoreTableSimilarityBody.get(2)/scoreTableSimilarityBody.get(2)*1+page1Rank*0.75;

        System.out.println(page1_final_score);
        System.out.println(page2_final_score);
        System.out.println(page3_final_score);

        Map<Integer, Double> calculatedScores2 = searchEngine.getSortedScoreTableSimilarity();
        assertTrue(calculatedScores2.get(0)-page1_final_score<0.001);
        assertTrue(calculatedScores2.get(1)-page2_final_score<0.001);
        assertTrue(calculatedScores2.get(2)-page3_final_score<0.001);

        System.out.println(calculatedScores2.get(0));
        System.out.println(calculatedScores2.get(1));
        System.out.println(calculatedScores2.get(2));
    }


}