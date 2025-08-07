package Search_Engine;

import Entity.*;

import jdbm.helper.FastIterator;
import Entity.TableName;
import jdbm.htree.HTree;
import org.htmlparser.util.ParserException;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Vector;
import Entity.ForwardList;
import Entity.Posting;
import Entity.ParentChild;
import Entity.Documents;



public class SearchEngine {
    private static SearchEngine searchEngine;
    private Spider spider;
    private HTree
            invertedIndexTitle,
            invertedIndexBody,
            forwardIndexTitle,
            forwardIndexBody,
            wordTable,
            docTable,
            PCRelation,
            URLTable;

    private ConcurrentHashMap<Integer, HashMap<String, Double>> bodyTermWeightTable, titleTermWeightTable;
    ConcurrentHashMap<Integer, Double>
            scoreTableSimilarityTitle,
            scoreTableSimilarityBody,
            scoreTableSimilarity,
            scoreTablePageRank;
    private LinkedHashMap<Integer, Double> sortedScoreTableSimilarity;

    private Integer totalDocNum;
    private Vector<String> query;


    private SearchEngine() throws ParserException, IOException {
        spider = Spider.getSpider();

        String stopwordsPath = getClass().getClassLoader().getResource("Document/stopwords.txt").getPath();
        stopwordsPath = URLDecoder.decode(stopwordsPath, StandardCharsets.UTF_8);
        //System.out.println(stopwordsPath);

        //https://www.cse.ust.hk/~kwtleung/COMP4321/testpage.htm
        spider.setSpider(
                "https://www.cse.ust.hk/~kwtleung/COMP4321/testpage.htm",
                300,
                stopwordsPath
        );
        System.out.println("Fetching...");
        spider.fetch(); //fetch whenever the search engine is created
        System.out.println("Fetching done");
        System.out.println("----------------------------------------------------------------------------------------");
        spider.commit();
        //get all the databases
        invertedIndexTitle = spider.getTable(TableName.PostingList_title);
        invertedIndexBody = spider.getTable(TableName.PostingList_body);
        forwardIndexTitle = spider.getTable(TableName.Forward_title);
        forwardIndexBody = spider.getTable(TableName.Forward_body);
        wordTable = spider.getTable(TableName.Word);
        docTable = spider.getTable(TableName.Document);
        PCRelation = spider.getTable(TableName.ParentChildRelation);
        URLTable = spider.getTable(TableName.URL);

        totalDocNum = spider.getCurrentPages();

        fillPageRankScoreTable(100, 0.85);
    }

    public static SearchEngine getSearchEngine() throws ParserException, IOException {
        if(searchEngine == null)
        {
            searchEngine = new SearchEngine();
        }
        return searchEngine;
    }

    public ConcurrentHashMap<Integer, HashMap<String, Double>> getBodyTermWeightTable() {
        return bodyTermWeightTable;
    }

    public void setQuery(Vector<String> query) throws IOException {
        this.query = query;

        bodyTermWeightTable = new ConcurrentHashMap<>();
        titleTermWeightTable = new ConcurrentHashMap<>();
        fillTermWeightTable(forwardIndexBody, invertedIndexBody, bodyTermWeightTable);
        fillTermWeightTable(forwardIndexTitle, invertedIndexTitle, titleTermWeightTable);

        scoreTableSimilarityTitle = new ConcurrentHashMap<>();
        scoreTableSimilarityBody = new ConcurrentHashMap<>();
        fillScoreTableSimilarity(scoreTableSimilarityTitle, titleTermWeightTable);
        fillScoreTableSimilarity(scoreTableSimilarityBody, bodyTermWeightTable);

        scoreTableSimilarity = new ConcurrentHashMap<>();
        fillFinalScoreTable();

        sortedScoreTableSimilarity = getTopElements(50);

        int resultCount = 0;
        //display the result
        for (Integer docID : sortedScoreTableSimilarity.keySet()) {
            System.out.println("DocID: " + docID + " Score: " + scoreTableSimilarity.get(docID));
            String url = (String) URLTable.get(docID);
            System.out.println("URL: " + url);
            System.out.println("Title: " + ((Documents) docTable.get(url)).title);
            System.out.println("----------------------------------------------------------------------------------------");

            resultCount++;
            if (resultCount == 50) {
                break;
            }
        }
    }

    /**
     * FIll the term weight tables according to the query on the fly
     * @param forwardIndex the forward index
     * @param termWeightTable the term weight table
     * @throws IOException
     */
    private void fillTermWeightTable(HTree forwardIndex,
                                     HTree invertedIndex,
                                     ConcurrentHashMap<Integer, HashMap<String, Double>> termWeightTable) throws IOException {
        (query).parallelStream().forEach(q -> {
            if (q.contains(" ")) { //phrase query
                try {
                    phraseQuery(forwardIndex, invertedIndex, termWeightTable, q);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            } else { //word query
                try {
                    wordQuery(forwardIndex, invertedIndex, termWeightTable, q);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }
        });
    }

    /**
     * Calculate the TF-IDF of the query for a phrase
     * (maybe divide the program into smaller functions)
     * @param forwardIndex the forward index
     * @param termWeightTable the term weight table
     * @param q the query
     * @throws IOException
     */
    private void phraseQuery(HTree forwardIndex,
                             HTree invertedIndex,
                             ConcurrentHashMap<Integer, HashMap<String, Double>> termWeightTable,
                             String q) throws IOException
    {
        //get the phrase ID
        StringTokenizer st = new StringTokenizer(q, " ");
        Vector<Integer> phraseID = new Vector<>();
        boolean termExistInWordTable = true;
        while (st.hasMoreTokens())
        {
            String token = st.nextToken();
            if (wordTable.get(token) == null)
            {
                termExistInWordTable = false;
                break;
            }
            Integer docID = ((Words) wordTable.get(token)).wordId;
            phraseID.add(docID);
        }

        Integer docFreq = 0;

        FastIterator iter = forwardIndex.keys();
        Integer docID;
        while ((docID = (Integer) iter.next()) != null) {
            termWeightTable.putIfAbsent(docID, new HashMap<>());
            if (!termExistInWordTable) {
                termWeightTable.get(docID).put(q, 0.0);
                continue;
            }

            //check if all the words in the phrase exist in the document
            boolean allExist = true;
            for (Integer wordID : phraseID) {
                if ( !((ForwardList) forwardIndex.get(docID)).list.contains(wordID) ) {
                    allExist = false;
                    break;
                }
            }
            if (!allExist) {
                termWeightTable.get(docID).put(q, 0.0);
                continue;
            }

            //calculate the TF
            //For phrase query, only consecutive words are considered
            Integer tf = 0;
            Integer firstWordIndex = phraseID.getFirst();

            Vector<Posting> PostingList = (Vector<Posting>) invertedIndex.get(firstWordIndex);
            for (Posting p : PostingList) {
                if (p.equals(docID)) {
                    Vector<Integer> wordLocation = p.wordLocation;

                    //for each location of the first word, check if the rest of the words are in the same location
                    for (int i = 0; i < wordLocation.size(); i++) {
                        boolean match = true;

                        //check if the rest of the words are in the same location with consecutive order
                        for (int j = 1; j < phraseID.size(); j++) {
                            Vector<Posting> PostingList2 = (Vector<Posting>) invertedIndex.get(phraseID.get(j));

                            //found keep track of whether the word is found in the same location
                            boolean found = false;
                            for (Posting p2 : PostingList2) {
                                if (p2.equals(docID)) {
                                    if (p2.wordLocation.contains(wordLocation.get(i) + j)) {
                                        found = true;
                                        break;
                                    }
                                }
                            }

                            //any word that is not found in the same location will make match false
                            if (!found) {
                                match = false;
                                break;
                            }
                        }

                        if (match) {
                            tf++;
                        }
                    }

                    break;
                }
            }

            if (tf != 0) {
                docFreq++;
            }

            //put tf into the term weight table
            termWeightTable.get(docID).put(q, (double) tf);
        } //while

        //calculate the IDF
        double idf;
        if (docFreq == 0) {
            idf = 0;
        }
        else
        {
            idf = Math.log10((double) totalDocNum / docFreq)/Math.log10(2);
        }

        //calculate the TF-IDF
        termWeightTable.keySet().parallelStream().forEach(docID2 -> {
            Double tfValue = termWeightTable.get(docID2).get(q);
            if (tfValue != null) {
                termWeightTable.get(docID2).put(q, tfValue * idf);
            } else {
                termWeightTable.get(docID2).put(q, 0.0);
            }
        });
    }

    /**
     * Calculate the TF-IDF of the query for a word
     * @param forwardIndex
     * @param termWeightTable
     * @param q
     * @throws IOException
     */
    private void wordQuery(HTree forwardIndex,
                           HTree invertedIndex,
                           ConcurrentHashMap<Integer, HashMap<String, Double>> termWeightTable,
                           String q) throws IOException
    {
        boolean termExistInWordTable = true;
        Integer wordID = null;

        if (wordTable.get(q) == null) {
            termExistInWordTable = false;
        } else {
            wordID = ((Words) wordTable.get(q)).wordId;
        }

        Integer docFreq = 0;

        FastIterator iter = forwardIndex.keys();
        Integer docID;
        while ((docID = (Integer) iter.next()) != null) {
            termWeightTable.putIfAbsent(docID, new HashMap<>());

            if (!termExistInWordTable) {
                termWeightTable.get(docID).put(q, 0.0);
                continue;
            }

            //check if the word exists in the document
            if (!((ForwardList) forwardIndex.get(docID)).list.contains(wordID)) {
                termWeightTable.get(docID).put(q, 0.0);
                continue;
            }

            //calculate the TF
            Integer tf = 0;
            Vector<Posting> PostingList = (Vector<Posting>) invertedIndex.get(wordID);
            for (Posting p : PostingList) {
                if (p.equals(docID)) {
                    tf += p.freq;
                    break;
                }
            }

            if (tf != 0) {
                docFreq++;
            }

            //put tf into the term weight table
            termWeightTable.get(docID).put(q, (double) tf);
        } //while

        //calculate the IDF
        double idf;
        if (docFreq == 0) {
            idf = 0;
        }
        else
        {
            idf = Math.log10((double) totalDocNum / docFreq)/Math.log10(2);
        }

        //calculate the TF-IDF
        termWeightTable.keySet().parallelStream().forEach(docID2 -> {
            Double tfValue = termWeightTable.get(docID2).get(q);
            if (tfValue != null) {
                termWeightTable.get(docID2).put(q, tfValue * idf);
            } else {
                termWeightTable.get(docID2).put(q, 0.0);
            }
        });
    }

    /**
     * Fill the score table for similarity based on Cosine Similarity
     * @param scoreTableSimilarity the score table for similarity
     * @param termWeightTable the term weight table
     */
    private void fillScoreTableSimilarity(ConcurrentHashMap<Integer, Double> scoreTableSimilarity, ConcurrentHashMap<Integer, HashMap<String, Double>> termWeightTable) {
        termWeightTable.keySet().forEach(docID -> scoreTableSimilarity.put(docID, 0.0));

        termWeightTable.keySet().parallelStream().forEach(docID -> {
            double dotProduct = 0;
            double normA = 0;
            double normB = 0;

            for (String q : query) {
                dotProduct += termWeightTable.get(docID).get(q);
                normA += Math.pow(termWeightTable.get(docID).get(q), 2);
                normB += 1;
            }

            if (normA != 0 && normB != 0) {
                double similarity = dotProduct / (Math.sqrt(normA) * Math.sqrt(normB));
                scoreTableSimilarity.put(docID, similarity);
            }
        });
    }

    /**
     * Fill the final score table with the title and body scores
     * Change the boost values here
     */
    private void fillFinalScoreTable() {
        final double titleBoost = 1.5;
        final double bodyBoost = 1.0;
        final double pageRankBoost = 0.75;

        //normalization
        double maxTitleScore = scoreTableSimilarityTitle.values().stream().max(Double::compare).orElse(1.0);
        double maxBodyScore = scoreTableSimilarityBody.values().stream().max(Double::compare).orElse(1.0);
        double maxPageRank = scoreTablePageRank.values().stream().max(Double::compare).orElse(1.0);

        double finalMaxTitleScore = maxTitleScore == 0.0 ? 1.0 : maxTitleScore;
        double finalMaxBodyScore = maxBodyScore == 0.0 ? 1.0 : maxBodyScore;
        double finalMaxPageRank = maxPageRank == 0.0 ? 1.0 : maxPageRank;

        scoreTableSimilarityBody.keySet().parallelStream()
                .forEach(docID -> {

                    double normalizedTitleScore = scoreTableSimilarityTitle.getOrDefault(docID, 0.0) / finalMaxTitleScore;
                    double normalizedBodyScore = scoreTableSimilarityBody.getOrDefault(docID, 0.0) / finalMaxBodyScore;
                    double normalizedPageRankScore = scoreTablePageRank.getOrDefault(docID, 0.0) / finalMaxPageRank;

                    double finalScore = titleBoost * normalizedTitleScore +
                                        bodyBoost * normalizedBodyScore +
                                        pageRankBoost * normalizedPageRankScore;

                    if (normalizedBodyScore == 0.0 && normalizedTitleScore == 0.0) {
                        finalScore = 0.0;
                    }

                    scoreTableSimilarity.put(docID, finalScore);
                });
    }

    /**
     * Get the top n elements from the score table
     * @param n the number of elements to get
     * @return the top n elements
     */
    LinkedHashMap<Integer, Double> getTopElements(int n) {
        PriorityQueue<Map.Entry<Integer, Double>> pq = new PriorityQueue<>(Map.Entry.comparingByValue());

        //insert all elements into the priority queue
        for (Map.Entry<Integer, Double> entry : scoreTableSimilarity.entrySet()) {
            pq.offer(entry);
            if (pq.size() > n) {
                pq.poll();
            }
        }

        //sort the priority queue in descending order
        LinkedHashMap<Integer, Double> topElements = new LinkedHashMap<>();
        List<Map.Entry<Integer, Double>> list = new ArrayList<>(pq);
        list.sort((a, b) -> b.getValue().compareTo(a.getValue()));

        //put the top elements into the linked hash map (linked to ensure order)
        for (Map.Entry<Integer, Double> entry : list) {
            topElements.put(entry.getKey(), entry.getValue());
        }

        return topElements;
    }

    /**
     * Fill the page rank score table
     * @param n the iteration number
     * @param d the damping factor
     */
    public void fillPageRankScoreTable(int n, double d) throws IOException {
        scoreTablePageRank = new ConcurrentHashMap<>();
        FastIterator iter = URLTable.keys();
        Integer docID;
        while ((docID = (Integer) iter.next()) != null) {
            scoreTablePageRank.put(docID, 1.0);
        }

        for (int i = 0; i < n; i++) {
            ConcurrentHashMap<Integer, Double> newScoreTablePageRank = new ConcurrentHashMap<>();

            scoreTablePageRank.keySet().parallelStream().forEach(doc -> {
                double score = 1.0 - d;
                ParentChild parentChild = null;

                try {
                    parentChild = (ParentChild) PCRelation.get(doc);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }

                if (parentChild != null && parentChild.parent != null && parentChild.child != null) {
                    for (Documents parentDoc : parentChild.parent) {

                        try {
                           ParentChild parentPC = (ParentChild) PCRelation.get(parentDoc.documentId);

                           if (scoreTablePageRank.containsKey(parentDoc.documentId)) {
                               score += d * scoreTablePageRank.get(parentDoc.documentId) / ((double) parentPC.child.size());
                           }
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }

                    }
                }
                newScoreTablePageRank.put(doc, score);
            });

            scoreTablePageRank = newScoreTablePageRank;
        }
    }

    //
    //
    //
    // Add to SearchEngine.java
    public LinkedHashMap<Integer, Double> getSortedScoreTableSimilarity() {
        return sortedScoreTableSimilarity;
    }

    public HTree getURLTable() {
        return URLTable;
    }

    public HTree getDocTable() {
        return docTable;
    }

    public HTree getForwardIndexBody() {
        return forwardIndexBody;
    }

    public HTree getInvertedIndexBody() {
        return invertedIndexBody;
    }

    public HTree getReverseWordTable() {
        return spider.getTable(TableName.Reverse_word);
    }

    public HTree getPCRelation() {
        return PCRelation;
    }

    public Vector<String> getChildLinks(Integer docID) throws IOException{
        Vector<String> childLinks = new Vector<>();
        HTree parentChildRelation = spider.getTable(TableName.ParentChildRelation);
        HTree urlTable = spider.getTable(TableName.URL);

        ParentChild parentChild = (ParentChild) parentChildRelation.get(docID);
        if (parentChild != null && parentChild.child != null) {
            for (Documents childDoc : parentChild.child) {
                FastIterator iter = urlTable.keys();
                Integer key;
                while((key= (Integer) iter.next())!=null){
                    if(childDoc.documentId.equals(key)){
                        childLinks.add((String) urlTable.get(key));
                        break;
                    }
                }
            }
        }
        return childLinks;
    }

    public Map<String, Integer> getTopKeywords(Integer docID) throws IOException {
        Map<String, Integer> keywordFrequencies = new HashMap<>();

        HTree forwardIndexBody = spider.getTable(TableName.Forward_body);
        HTree reverseWordTable = spider.getTable(TableName.Reverse_word);
        HTree postingListBody = spider.getTable(TableName.PostingList_body);

        ForwardList forwardList = (ForwardList) forwardIndexBody.get(docID);
        if (forwardList == null || forwardList.list.isEmpty()) {
            return keywordFrequencies; // Empty map if no keywords
        }

        for (Integer wordId : forwardList.list) {
            String keyword = (String) reverseWordTable.get(wordId);
            Vector<Posting> postings = (Vector<Posting>) postingListBody.get(wordId);

            if (keyword != null && postings != null) {
                for (Posting posting : postings) {
                    if (posting.equals(docID)) {
                        keywordFrequencies.put(keyword, posting.freq);
                        break; // Found the posting for this document
                    }
                }
            }
        }

        // Sort keywords by frequency in descending order
        return keywordFrequencies.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(5) // Get top 5
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (e1, e2) -> e1,
                        LinkedHashMap::new)); // Maintain order
    }

    public Vector<String> getParentLinks(Integer docID) throws IOException{
        Vector<String> parentLinks = new Vector<>();
        HTree parentChildRelation = spider.getTable(TableName.ParentChildRelation);
        HTree urlTable = spider.getTable(TableName.URL);

        ParentChild parentChild = (ParentChild) parentChildRelation.get(docID);
        if (parentChild != null && parentChild.parent != null) {
            for (Documents parentDoc : parentChild.parent) {
                // Iterate through URL table to find the URL corresponding to parentDoc
                FastIterator iter = urlTable.keys();
                Integer key;
                while((key= (Integer) iter.next())!=null){
                    if(parentDoc.documentId.equals(key)){
                        parentLinks.add((String) urlTable.get(key));
                        break;
                    }
                }
            }
        }
        return parentLinks;
    }

    // Corrected getAllIndexedKeywords() method
    public Set<String> getAllIndexedKeywords() {
        Set<String> keywords = new HashSet<>();
        try {
            // Assuming wordTable contains all the stemmed keywords
            if (wordTable != null) {
                FastIterator iter = wordTable.keys();
                Object key;
                while ((key = iter.next()) != null) {
                    if (key instanceof String) {  // Ensure the key is a String
                        keywords.add((String) key);
                    }
                }
            }
        } catch (IOException e) {
            e.printStackTrace(); // Handle the exception appropriately
            return null; // Or throw the exception
        }
        return keywords;
    }

    public Map<Integer, Double> getScoreTablePageRank() {
        return scoreTablePageRank;
    }


    public Map<Integer, Double> getScoreTableSimilarity() {
        return scoreTableSimilarity;
    }


    public Map<Integer, Double> getScoreTableSimilarityTitle() {
        return scoreTableSimilarityTitle;
    }

    public Map<Integer, Double> getScoreTableSimilarityBody() {
        return scoreTableSimilarityBody;
    }
} //class
