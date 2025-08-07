package Search_Engine;

import Entity.*;

import jdbm.htree.HTree;
import org.htmlparser.util.ParserException;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.Vector;


import org.jsoup.nodes.Document;



import static org.junit.jupiter.api.Assertions.*;

class SpiderTest {
    private static HTree invertedIndexTitle,
            invertedIndexBody,
            forwardIndexTitle,
            forwardIndexBody,
            wordTable,
            docTable,
            PCRelation,
            URLTable;

    private static Spider spider;

    @BeforeAll
    static void setUp() throws IOException, ParserException {
        spider = Spider.getSpider();
        spider.setSpider("http://localhost:8080/Search_Engine/TestingPages/TestPage.html",
        10,
        "C://Tomcat11.0//webapps//Comp4321_Project_G12//src//main//java//Document//stopwords.txt");
        spider.fetch();
        spider.commit();
        invertedIndexTitle = spider.getTable(TableName.PostingList_title);
        invertedIndexBody = spider.getTable(TableName.PostingList_body);
        forwardIndexTitle = spider.getTable(TableName.Forward_title);
        forwardIndexBody = spider.getTable(TableName.Forward_body);
        wordTable = spider.getTable(TableName.Word);
        docTable = spider.getTable(TableName.Document);
        PCRelation = spider.getTable(TableName.ParentChildRelation);
        URLTable = spider.getTable(TableName.URL);
    }

    @Test
    void invalidTableDetection() throws ParserException, IOException {

        assertNotNull(invertedIndexTitle);
        assertNotNull(invertedIndexBody);
        assertNotNull(forwardIndexTitle);
        assertNotNull(forwardIndexBody);
        assertNotNull(wordTable);
        assertNotNull(docTable);
        assertNotNull(PCRelation);
        assertNotNull(URLTable);
    }

    @Test
    void testDocumentAndUrl() throws IOException {
        assertEquals(0,((Documents)docTable.get("http://localhost:8080/Search_Engine/TestingPages/TestPage.html")).documentId);
        assertEquals(1,((Documents)docTable.get("http://localhost:8080/Search_Engine/TestingPages/Test2.html")).documentId);
        assertEquals("http://localhost:8080/Search_Engine/TestingPages/TestPage.html",URLTable.get(0));
        assertEquals("http://localhost:8080/Search_Engine/TestingPages/Test2.html",URLTable.get(1));
    }

    @Test
    void testWord() throws IOException {
        assertEquals(0,((Words)wordTable.get("hong")).wordId);
        assertEquals(1,((Words)wordTable.get("kong")).wordId);
        assertEquals(2,((Words)wordTable.get("univers")).wordId);
        assertEquals(5,((Words)wordTable.get("test")).wordId);
        assertEquals(7,((Words)wordTable.get("hello")).wordId);
    }

    @Test
    void testForward() throws IOException {
        ForwardList forwardListTitle1 = (ForwardList) forwardIndexTitle.get(0);
        ForwardList forwardListBody1 = (ForwardList) forwardIndexBody.get(0);
        assertTrue(forwardListTitle1.list.containsAll(List.of(5,6)));
        assertTrue(forwardListBody1.list.containsAll(List.of(0,1,2,3,4)));

        ForwardList forwardListTitle2 = (ForwardList) forwardIndexTitle.get(1);
        ForwardList forwardListBody2 = (ForwardList) forwardIndexBody.get(1);

        //'test'
        assertEquals(List.of(5),forwardListTitle2.list);

        //'hello hong kong'
        assertTrue(forwardListBody2.list.containsAll(List.of(0,1,7)));
    }

    @Test
    void testPostingList() throws IOException {
        //'test'
        Vector<Posting> postingsTitle = (Vector<Posting>) invertedIndexTitle.get(5);
        //'hong'
        Vector<Posting> postingsBody1 = (Vector<Posting>) invertedIndexBody.get(0);
        //'kong'
        Vector<Posting> postingsBody2 = (Vector<Posting>) invertedIndexBody.get(1);

        postingsTitle.forEach(p->{
            if(p.doc==0){
                assertEquals(1,p.freq);
                assertEquals(List.of(0),p.wordLocation);
            }
            if(p.doc==1){
                assertEquals(1,p.freq);
                assertEquals(List.of(0),p.wordLocation);
            }
        });

        postingsBody1.forEach(p->{
            if(p.doc==0){
                assertEquals(1,p.freq);
                assertEquals(List.of(0),p.wordLocation);
            }
            if(p.doc==1){
                assertEquals(2,p.freq);
                assertEquals(List.of(1,3),p.wordLocation);
            }
        });

        postingsBody2.forEach(p->{
            if(p.doc==0){
                assertEquals(1,p.freq);
                assertEquals(List.of(1),p.wordLocation);
            }
            if(p.doc==1){
                assertEquals(2,p.freq);
                assertEquals(List.of(2,4),p.wordLocation);
            }
        });
    }

    @Test
    void testPCRelation() throws IOException {
        ParentChild parentChild1 = (ParentChild) PCRelation.get(0);
        ParentChild parentChild2 = (ParentChild) PCRelation.get(1);

        assertTrue(parentChild1.parent.isEmpty());
        assertEquals(1,parentChild1.child.getFirst().documentId);

        assertEquals(0,parentChild2.parent.getFirst().documentId);
        assertTrue(parentChild2.child.isEmpty());
    }

    @Test
    void modify() throws IOException {
        URL _url = new URL("http://localhost:8080/Search_Engine/TestingPages/TestPage.html");
        HttpURLConnection connection = (HttpURLConnection)_url.openConnection();
        // Send a HEAD request to reduce data transfer
        connection.setRequestMethod("HEAD");

        // Load the HTML file
        File inputFile = new File("C:\\Tomcat11.0\\webapps\\Comp4321_Project_G12\\src\\main\\webapp\\TestingPages\\TestPage.html"); // Provide the path to your HTML file
        Document doc = Jsoup.parse(inputFile, "UTF-8");

        // Modify the body content
        Element body = doc.body();

        // Replace the body content
        body.html(
                "Hong Kong University Of Stress And Hello" +
                "<a href='http://localhost:8080/Search_Engine/TestingPages/Test1.html'></a>");

        // Save the modified HTML back to the file
        // Note: This will overwrite the original file
        java.nio.file.Files.write(inputFile.toPath(), doc.outerHtml().getBytes());
    }

    @AfterAll
    static void close() throws IOException {
        spider.close();
    }

}