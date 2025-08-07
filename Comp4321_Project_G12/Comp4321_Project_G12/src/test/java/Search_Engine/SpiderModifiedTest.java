package Search_Engine;

import Entity.*;
import jdbm.htree.HTree;
import org.htmlparser.util.ParserException;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Vector;

import static org.junit.jupiter.api.Assertions.*;

class SpiderModifiedTest {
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
        assertEquals(2,((Documents)docTable.get("http://localhost:8080/Search_Engine/TestingPages/Test1.html")).documentId);
        assertEquals("http://localhost:8080/Search_Engine/TestingPages/TestPage.html",URLTable.get(0));
        assertEquals("http://localhost:8080/Search_Engine/TestingPages/Test1.html",URLTable.get(2));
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
        assertTrue(forwardListBody1.list.containsAll(List.of(0,1,2,3,7)));

        ForwardList forwardListTitle2 = (ForwardList) forwardIndexTitle.get(2);
        ForwardList forwardListBody2 = (ForwardList) forwardIndexBody.get(2);

        //'test'
        assertEquals(List.of(5),forwardListBody2.list);

        //'hello'
        assertTrue(forwardListTitle2.list.contains(7));
    }

    @Test
    void testPostingList() throws IOException {
        //'test'
        Vector<Posting> postingsTitle = (Vector<Posting>) invertedIndexTitle.get(5);
        //'test'
        Vector<Posting> postingsBody1 = (Vector<Posting>) invertedIndexBody.get(5);
        //'hello'
        Vector<Posting> postingsBody2 = (Vector<Posting>) invertedIndexBody.get(7);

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
            assertEquals(2,p.doc);
            assertEquals(1,p.freq);
            assertEquals(List.of(0),p.wordLocation);

        });

        postingsBody2.forEach(p->{
            if(p.doc==0){
                assertEquals(1,p.freq);
                assertEquals(List.of(4),p.wordLocation);
            }
            if(p.doc==1){
                assertEquals(1,p.freq);
                assertEquals(List.of(0),p.wordLocation);
            }
        });
        assertEquals(4,((Words)wordTable.get("tension")).wordId);
        //((Vector<Posting>) invertedIndexBody.get(6)).forEach(p-> System.out.println(p.doc));
        assertTrue(((Vector<Posting>) invertedIndexBody.get(4)).isEmpty());
    }

    @Test
    void testPCRelation() throws IOException {
        ParentChild parentChild1 = (ParentChild) PCRelation.get(0);
        ParentChild parentChild2 = (ParentChild) PCRelation.get(1);
        ParentChild parentChild3 = (ParentChild) PCRelation.get(2);

        assertTrue(parentChild1.parent.isEmpty());
        assertEquals(1, parentChild1.child.size());
        assertEquals(2,parentChild1.child.getFirst().documentId);



        assertTrue(parentChild2.parent.isEmpty());
        assertTrue(parentChild2.child.isEmpty());

        assertEquals(0,parentChild3.parent.getFirst().documentId);
        assertTrue(parentChild3.child.isEmpty());
    }

    @Test
    void unused(){
        spider.printAll("unused.txt");
    }

    @AfterAll
    static void close() throws IOException {
        spider.close();
    }
}