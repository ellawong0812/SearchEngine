package Search_Engine;

import Entity.*;

import jdbm.RecordManager;
import jdbm.RecordManagerFactory;
import jdbm.helper.FastIterator;
import jdbm.htree.HTree;

import org.htmlparser.beans.LinkBean;
import org.htmlparser.util.ParserException;

import java.io.*;

import java.net.HttpURLConnection;
import java.net.URL;

import java.util.*;
import java.util.stream.IntStream;

import org.jsoup.HttpStatusException;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

/**
 * Spider is a class that help with fetching all the documents and words given an url
 */
public class Spider
{

    /**
     * Inner class Indexer help with indexing urls and words
     */
    private class Indexer
    {
        private RecordManager recman;

        private Porter porter;
        private HashSet<String> stopWords;
        private final Map<TableName, HTree> hashtables = new EnumMap<>(TableName.class);
        private Integer wordId = 0;

        /**
         * Initialize the indexer
         * @param recordManager the name of the database1
         * @param stopWordsFilePath the path of the stop word file
         * @throws IOException
         */
        Indexer(String recordManager, String stopWordsFilePath) throws IOException
        {
            recman = RecordManagerFactory.createRecordManager(recordManager);

            //Initialize hash tables
            List.of(TableName.values()).stream().forEach(tableName->
            {
                long recid = 0;
                try {
                    recid = recman.getNamedObject(tableName.toString());
                    HTree hashtable;
                    if (recid != 0)
                    {
                        hashtable = HTree.load(recman, recid);
                    }
                    else
                    {
                        hashtable = HTree.createInstance(recman);
                        recman.setNamedObject(tableName.toString(), hashtable.getRecid());
                    }
                    hashtables.put(tableName, hashtable);
                }
                catch (IOException ex)
                {
                    throw new RuntimeException(ex);
                }
            });

            //initialize stop words and stemming algorithm
            porter = new Porter();
            stopWords = new HashSet<String>();

            File file = new File(stopWordsFilePath);
            FileInputStream fis = new FileInputStream(file);
            BufferedReader in = new BufferedReader(new InputStreamReader(fis));


            //InputStream fis = getClass().getClassLoader().getResourceAsStream(stopWordsFilePath);
            //if (fis == null) {
            //    throw new IOException("Stopwords file not found in classpath: " + stopWordsFilePath);
            //}
            //BufferedReader in = new BufferedReader(new InputStreamReader(fis));


            String line;
            do
            {
                line = in.readLine();
                if(line != null&& line.length() > 0)
                {
                    stopWords.add(line);
                }
            }while(line!=null);



            //find the last access url in previous turn
            HTree urlTable = hashtables.get(TableName.URL);
            Integer key;
            FastIterator keys = urlTable.keys();
            Integer documentID = null;
            while((key= (Integer) keys.next())!=null){
                if(documentID==null){
                    documentID = key;
                }
                else {
                    documentID = key < documentID ? documentID : key;
                }
            }
            if(documentID==null){
                updateDB = false;
            }
            else{
                current_pages = documentID+1;
                previous_pages_count = documentID;
                lastAccessUrl = (String)urlTable.get(documentID);
            }

            FastIterator keys1 = hashtables.get(TableName.Word).keys();
            String key1;
            while((key1 = (String) keys1.next())!=null){
                wordId++;
            }
        }

        /**
         * Commit all file (store all the change)
         * @throws IOException
         */
        public void commit() throws IOException
        {
            recman.commit();
        }

        /**
         * Commit resource manager
         * @throws IOException
         */
        public void close() throws IOException {
            recman.close();
        }

        /**
         * perform the indexing base on the type
         * @param url the document you want to index
         * @param bodyWords a list of words extract from body
         * @param titleWords a list of words extract from title
         * @param lastModified last modified date of document
         */
        public void index(String url,
                          Vector<String> bodyWords,
                          Vector<String> titleWords,
                          Long lastModified,
                          String title,
                          Boolean update) throws IOException
        {
            //remove stop words and transform all words to stems
            Vector<String> bodyStems = new Vector<>(bodyWords.stream().map(word->word.toLowerCase()).filter(word->!isStopWord(word)).map(this::stem).toList());
            Vector<String> titleStems = new Vector<>(titleWords.stream().map(word->word.toLowerCase()).filter(word->!isStopWord(word)).map(this::stem).toList());

            while(bodyStems.contains("")){
                bodyStems.remove("");
            }
            while(titleStems.contains("")){
                titleStems.remove("");
            }

            //indexing
            HTree document = hashtables.get(TableName.Document);
            HTree urlTable = hashtables.get(TableName.URL);
            HTree word = hashtables.get(TableName.Word);
            HTree reverse_word = hashtables.get(TableName.Reverse_word);
            HTree forward_title = hashtables.get(TableName.Forward_title);
            HTree forward_body = hashtables.get(TableName.Forward_body);
            HTree Words_title = hashtables.get(TableName.PostingList_title);
            HTree Words_body = hashtables.get(TableName.PostingList_body);

            //insert posting must before insert forward list for update
            Documents d = insertAndGetDocuments(url, lastModified, bodyStems, titleStems, document, urlTable, title);
            insertPostingAndWord(bodyStems, word, reverse_word, Words_body, forward_body, d, update);
            insertPostingAndWord(titleStems, word, reverse_word, Words_title, forward_title, d, update);
            insertForward(bodyStems, word, forward_body, Words_body, d);
            insertForward(titleStems, word, forward_title, Words_title, d);

        }

        /**
         * Create document instance and insert document information
         * @param url url of document
         * @param lastModified the last modified date of document
         * @param bodyStems a list of stems from document body
         * @param titleStems a list of stems from document title
         * @param document document table
         * @param title document title
         * @return Created document instance
         * @throws IOException
         */
        private Documents insertAndGetDocuments(String url,
                                                Long lastModified,
                                                Vector<String> bodyStems,
                                                Vector<String> titleStems,
                                                HTree document,
                                                HTree urlTable,
                                                String title) throws IOException
        {
            //document table mapping
            Object prev = document.get(url);
            Documents d;
            if(prev != null)
            {
                d = (Documents) prev;
                d.length = bodyStems.size()+titleStems.size();
                d.lastModified = lastModified;
                d.title = title;
            }
            else
            {
                d = new Documents(current_pages++, bodyStems.size()+titleStems.size(), lastModified, title);
            }
            document.put(url, d);
            urlTable.put(d.documentId,url);
            return d;
        }

        /**
         * insert document information and words to forward and word table
         * @param wordStems a list of stems
         * @param word word table
         * @param forward forward table
         * @param word_table posting list table
         * @param d document instance
         * @throws IOException
         */
        private void insertForward(Vector<String> wordStems,
                                          HTree word,
                                          HTree forward,
                                          HTree word_table,
                                          Documents d
                                          ) throws IOException
        {
            //word table mapping and forward Indexing
            ForwardList forwardList;
            forwardList = new ForwardList(new Vector<Integer>());

            wordStems.parallelStream().distinct().forEach(stem->
            {
                try {
                    Integer word_id = ((Words)word.get(stem)).wordId;
                    forwardList.list.add(word_id);
                }
                catch (IOException e)
                {
                    throw new RuntimeException(e);
                }
            });
            forward.put(d.documentId, forwardList);
        }

        /**
         * insert document information and words to posting list
         * @param stems a list of stem
         * @param forward forward table
         * @param word word table
         * @param reverse_word reverse word table
         * @param word_table posting list table
         * @param d document instance
         * @throws IOException
         * @param update whether the document existed before
         */
        private void insertPostingAndWord(Vector<String> stems, HTree word, HTree reverse_word, HTree word_table, HTree forward, Documents d, Boolean update) throws IOException
        {
            //update posting list
            if(update){
                Object o = forward.get(d.documentId);
                if(o!=null){
                    ForwardList forwardList = (ForwardList) o;
                    forwardList.list.forEach(w->{
                        try {
                            Vector<Posting> postings = (Vector<Posting>)word_table.get(w);
                            Posting first = postings.stream().filter(posting -> posting.equals(d.documentId)).toList().getFirst();
                            postings.remove(first);
                            word_table.put(w, postings);
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                    });
                }
            }

            //Words posting list
            IntStream.range(0, stems.size()).forEach(index -> {
                try {
                    Object o = word.get(stems.get(index));
                    if(o==null){
                        reverse_word.put(wordId, stems.get(index));
                        word.put(stems.get(index), new Words(wordId++));
                        o = word.get(stems.get(index));
                    }
                    Integer wordId = ((Words)o).wordId;
                    Object temp = word_table.get(wordId);
                    Vector<Posting> postings;
                    if (temp == null) {
                        postings = new Vector<>();
                        Vector<Integer> locations = new Vector<>();
                        locations.add(index);
                        Posting posting = new Posting(d.documentId, 1, locations);
                        postings.add(posting);
                        word_table.put(wordId, postings);
                    } else {
                        postings = (Vector<Posting>) temp;
                        List<Posting> list = postings.parallelStream().filter(posting -> posting.equals(d.documentId)).toList();
                        if (!list.isEmpty()) {
                            Posting posting = list.getFirst();
                            posting.freq = posting.freq + 1;
                            posting.wordLocation.add(index);

                        } else {
                            Vector<Integer> locations = new Vector<>();
                            locations.add(index);
                            Posting posting = new Posting(d.documentId, 1, locations);
                            postings.add(posting);

                        }
                        word_table.put(wordId, postings);
                    }
                }catch (IOException e){
                    throw new RuntimeException(e);
                }
            });
        }


        /**
         * check whether str is stop word
         * @param str word
         * @return true if the str is stop word, false otherwise
         */
        public boolean isStopWord(String str)
        {
            return stopWords.contains(str);
        }

        /**
         * Transforms words into stems using the Porter’s algorithm
         * @param word a word
         * @return a stem
         */
        public String stem(String word)
        {
            return porter.stripAffixes(word);
        }

        /**
         * get the corresponding hashtable base on the tableName
         * @param tableName the name of the hash table under TableName class
         * @return the corresponding hashtable
         */
        public HTree getHashtable(TableName tableName)
        {
            return hashtables.get(tableName);
        }

        /**
         * Helper function for testing program
         * @param output the path of output file
         */
        @Deprecated
        public void printAll(String output){
            try (BufferedWriter writer = new BufferedWriter(new FileWriter(output)))
            {
                HTree documentTable = indexer.getHashtable(TableName.Document);
                HTree urlTable = indexer.getHashtable(TableName.URL);
                HTree postingListBody = indexer.getHashtable(TableName.PostingList_body);
                HTree postingListTitle = indexer.getHashtable(TableName.PostingList_title);

                //**does keyword need include words within title?
                //Since the title is already one of the output, i guess not -Kevin
                HTree forwardBody = spider.indexer.getHashtable(TableName.Forward_body);
                HTree forwardTitle = spider.indexer.getHashtable(TableName.Forward_title);


                HTree reverse_word = spider.indexer.getHashtable(TableName.Reverse_word);
                for (int i = 0; i < current_pages; i++)
                {
                    Object url_temp = urlTable.get(i);

                    if(url_temp!=null) {
                        String url = (String) url_temp;
                        Documents document = (Documents) documentTable.get(url);
                        // Write page information
                        writer.write("Page title: " + document.title + "\n"); // Title
                        writer.write("URL: " + url + "\n");
                        writer.write("Last modification date: " + new Date(document.lastModified) + ", Size: " + document.length + "\n");

                        writer.write("Keywords: ");
                        writeKeywords(writer, forwardBody, forwardTitle, reverse_word, postingListBody, postingListTitle, document.documentId);
                        writer.newLine();

                        // Write child links (up to 10, as required)
                        writeChildLinks(writer, url, documentTable);

                        writer.write("————————————————————————————————————————————————————————————————————————————————————\n");
                    }
                }

            }
            catch (IOException e)
            {
                throw new RuntimeException(e);
            }
        }

        /**
         * Helper function for printing
         * @param writer an instance of BufferedWriter
         * @param forwardListBody forward table for document body
         * @param forwardListTitle forward table for document title
         * @param reverse_word reversed word table
         * @param postingListBody posting list table
         * @param postingListTitlte posting list title
         * @param documentId id of the document
         * @throws IOException
         */
        @Deprecated
        private void writeKeywords(BufferedWriter writer,
                                   HTree forwardListBody,
                                   HTree forwardListTitle,
                                   HTree reverse_word,
                                   HTree postingListBody,
                                   HTree postingListTitlte,
                                   Integer documentId) throws IOException
        {
            // Get the list of wordIDs from the Forward table for the document
            ForwardList forwardListB = (ForwardList) forwardListBody.get(documentId);
            ForwardList forwardListT = (ForwardList) forwardListTitle.get(documentId);
            Vector<Posting> postings_temp = new Vector<>();
            HashMap<Posting,String> postingToString = new HashMap<>();
            HashMap<String,Posting> stringToPosting = new HashMap<>();

            int count = 0;

            for (Integer wordId : forwardListB.list)
            {
                //System.out.println(wordId);
                // Get the actual word using the reverse Word table
                String actualWord = (String) reverse_word.get(wordId);

                // Use the wordID to fetch postings from postingListBody
                Object o = postingListBody.get(wordId);
                if (o != null) {
                    Vector<Posting> postings = (Vector<Posting>) o;
                    for (Posting posting : postings)
                    {
                        if (posting.equals(documentId))
                        {
                            postings_temp.add(posting);
                            postingToString.put(posting,actualWord);
                            stringToPosting.put(actualWord,posting);
                            break;
                        }
                    }
                }
            }

            for (Integer wordId : forwardListT.list){
                String actualWord = (String) reverse_word.get(wordId);
                Object o = postingListTitlte.get(wordId);
                if (o != null) {
                    Vector<Posting> postings = (Vector<Posting>) o;
                    for (Posting posting : postings){
                        if (posting.equals(documentId)){
                            if(stringToPosting.containsKey(actualWord)){
                                Posting post = stringToPosting.get(actualWord);
                                post.freq+=posting.freq;
                            }
                            else{
                                postings_temp.add(posting);
                                postingToString.put(posting,actualWord);
                                stringToPosting.put(actualWord,posting);
                            }
                            break;
                        }
                    }
                }
            }

            postings_temp.sort((p1,p2)-> {
                if(p1.freq>p2.freq){
                    return -1;
                }
                else if(p1.freq<p2.freq){
                    return 1;
                }
                else{
                    String word1 = postingToString.get(p1);
                    String word2 = postingToString.get(p2);
                    return word1.compareTo(word2);
                }
            });


            for(Posting posting : postings_temp){
                String word = postingToString.get(posting);



                writer.write(postingToString.get(posting) + " " + posting.freq + "; ");
                count++;
                if(count>=10) break;
            }
        }

        /**
         * Helper function for printing
         * @param writer an instance of BufferedWriter
         * @param parentUrl an url that you want to retrieve(get its child links)
         * @param urlTable document table
         * @throws IOException
         */
        @Deprecated
        private void writeChildLinks(BufferedWriter writer, String parentUrl, HTree urlTable) throws IOException
        {
            // Fetch child links from the parent-child relation database
            Vector<Documents> childLinks = ((ParentChild)ParentChildRelation.get(((Documents)urlTable.get(parentUrl)).documentId)).child;
            int count = 0;
            for (Documents childLink : childLinks)
            {
                FastIterator iter = urlTable.keys();
                String key;
                while((key = (String)iter.next()) != null)
                {
                    if(childLink.equals((Documents)urlTable.get(key)))
                    {
                        writer.write(key + "\n");
                        break;
                    }
                }
                count++;
                if (count >= 10) break; // Limit to 10 child links
            }
        }
    }

    private static Spider spider;
    private String url;
    private Vector<String> urls = new Vector<>();
    private Integer required_pages;
    private Integer previous_pages_count = 0;
    private Integer current_pages = 0;
    private Indexer indexer;
    private HTree ParentChildRelation;
    private Boolean updateDB = true;
    private String lastAccessUrl = null;
    private Spider(){}

    /**
     * get the Spider
     * @return Spider instance
     */
    public static Spider getSpider()
    {
        if(spider==null)
        {
            spider = new Spider();
        }
        return spider;
    }

    /**
     * set the spider
     * @param url the initial url
     * @param required_pages the pages need to be fetched
     * @param stopWordsFilePath file path of stopwords.txt
     * @throws IOException
     */
    public void setSpider(String url, Integer required_pages, String stopWordsFilePath) throws IOException
    {
        this.url = url;
        this.urls.add(url);
        this.required_pages = required_pages;
        indexer = new Indexer("Spider",stopWordsFilePath);
        ParentChildRelation = indexer.getHashtable(TableName.ParentChildRelation);
    }


    /**
     *Helper function for extracting all the links given an url
     * @param url a string representing the url we want to extract
     * @param urlTable document table
     */
    private void extractLinks(String url, HTree urlTable)
    {
        // extract links in url
        Boolean updateLink = true;
        LinkBean lb = new LinkBean();
        lb.setURL(url);
        URL[] URL_array = lb.getLinks();
        for(URL _url:URL_array){
            String link = String.valueOf(_url);
            urls.add(link);
            try {
                if(updateLink){
                    parentChildLink(url, link, urlTable, updateLink);
                    updateLink = false;
                }
                else{
                    parentChildLink(url, link, urlTable, updateLink);
                }

            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }

   /**
    * Helper function for extract all the words from document body tag
     * @param document the document we get from url
     * @return a list of words
     */
    private Vector<String> extractWordsBody(Document document)
    {
        String body= document.body().text();
        StringTokenizer st=new StringTokenizer(body);
        Vector<String> words = new Vector();
        while (st.hasMoreTokens())
            words.add(st.nextToken());
        return words;
    }

    /**
     * Helper function for extract all the words from title string
     * @param title a string which represent the title of the document
     * @return a list of words
     */
    private Vector<String> extractWordsTitle(String title)
    {
        StringTokenizer st=new StringTokenizer(title);
        Vector<String> words = new Vector();
        while (st.hasMoreTokens())
            words.add(st.nextToken());
        return words;
    }
    
    /**
     *fetch all the words and links
     */
    public void fetch() throws ParserException, IOException
    {
        int index = 0;
        while(!urls.isEmpty()&&index<required_pages)
        {
            url = urls.removeFirst();
            URL _url = new URL(url);
            // Open a connection to the URL
            HttpURLConnection connection = (HttpURLConnection)_url.openConnection();
            // Send a HEAD request to reduce data transfer
            connection.setRequestMethod("HEAD");
            // Get the Last-Modified header
            long lastModified = connection.getLastModified();
            HTree docTable = indexer.getHashtable(TableName.Document);
            Object d = docTable.get(url);
            if(URL_check(d, lastModified, docTable, url)) index++;
        }
    }

    /**
     * For each url retrieved, perform URL_check to see whether it already exist on the
     * inverted index. If existed, check the last modification date of the URL is not later
     * than that recorded in the index
     * @param d a Documents object of the current url
     * @param lastModified last modified day of this url link
     * @param docTable document table
     * @param url an url you want to check and extract links from it
     */
    private Boolean URL_check(Object d, long lastModified, HTree docTable, String url) throws ParserException, IOException
    {
        try {

            if(d ==null)
            {
                Document document = Jsoup.connect(url).get();
                Vector<String> bodyWords = extractWordsBody(document);
                String title = document.title();
                Vector<String> titleWords = extractWordsTitle(title);

                indexer.index(url, bodyWords, titleWords, lastModified, title, false);
                //need put after for parentChildLink function
                extractLinks(url, docTable);
                return true;
            }
            else{
                if(((Documents) d).lastModified< lastModified)
                {
                        //System.out.println(((Documents) d).documentId);
                        extractLinks(url, docTable);
                        Document document = Jsoup.connect(url).get();
                        Vector<String> bodyWords = extractWordsBody(document);
                        String title = document.title();
                        Vector<String> titleWords = extractWordsTitle(title);
                        indexer.index(url, bodyWords, titleWords, lastModified, title, true);
                        return true;

                }
                else if(updateDB){
                    extractLinks(url, docTable);
                    //what if url not exist? like broken link
                    if(url.equals(lastAccessUrl)){
                        updateDB = false;
                    }
                }
        }

        } catch (HttpStatusException e) {
            System.err.println("HTTP error fetching URL. Status=" + e.getStatusCode() + ", URL=" + e.getUrl());
        } catch (IOException e) {
            e.printStackTrace();
        }

        return false;
    }

    /**
     * Helper function for test program
     * @param output the path of output file
     */
    @Deprecated
    public void printAll(String output)
    {
        indexer.printAll(output);
    }

    /**
     * Helper function to build the parent child relationship among urls
     * @param parentUrl the parent url
     * @param childUrl the child url
     * @param urlTable the document table
     * @throws IOException
     */
    public void parentChildLink(String parentUrl, String childUrl, HTree urlTable, Boolean updateLink) throws IOException
    {
        Documents p = (Documents)urlTable.get(parentUrl);

        //for final page being fetched
        if(required_pages+previous_pages_count<=current_pages)
        {
            Object temp = ParentChildRelation.get(p.documentId);
            if(temp==null)
            {
                ParentChild parentChild = new ParentChild();
                ParentChildRelation.put(p.documentId, parentChild);
            }
            return;
        }

        //now the c is not necessarily existed in the database
        //we create an instance in the database with date = 0
        //then this instance must be updated later
        Object o = urlTable.get(childUrl);
        Documents c;
        if (o == null)
        {
            c = new Documents(current_pages++,0, (long) -1,null);
            urlTable.put(childUrl, c);
        }
        else
        {
            c = (Documents)o;
        }

        Object temp1 = ParentChildRelation.get(p.documentId);
        if(temp1!=null)
        {
            if(updateLink){
                ParentChild parentChild_new= new ParentChild();
                ParentChild parentChild_old = (ParentChild)temp1;
                parentChild_new.parent = parentChild_old.parent;
                parentChild_new.child.add(c);
                ParentChildRelation.put(p.documentId, parentChild_new);

                //update parent for all previous child
                FastIterator keys = ParentChildRelation.keys();
                Integer key;
                while ((key=(Integer) keys.next())!=null){
                    ParentChild o1 = (ParentChild) ParentChildRelation.get(key);
                    o1.parent.remove(p);
                    ParentChildRelation.put(key, o1);
                }
            }
            else{
                ParentChild parentChild = (ParentChild)temp1;
                parentChild.child.add(c);
            }
        }
        else
        {
            ParentChild parentChild = new ParentChild();
            parentChild.child.add(c);
            ParentChildRelation.put(p.documentId, parentChild);
        }

        Object temp2 = ParentChildRelation.get(c.documentId);
        if(temp2!=null)
        {
            ParentChild parentChild = (ParentChild)temp2;
            Vector<Documents> parent = parentChild.parent;
            if(!parent.contains(p))
                parentChild.parent.add(p);
        }
        else
        {
            ParentChild parentChild = new ParentChild();
            parentChild.parent.add(p);
            ParentChildRelation.put(c.documentId, parentChild);
        }
    }

    /**
     * commit all changes
     * @throws IOException
     */
    public void commit() throws IOException
    {
        indexer.commit();
    }

    /**
     * close the resource manager
     * @throws IOException
     */
    public void close() throws IOException
    {
        indexer.close();
    }


    /**
     * get the table from the database
     * @param tableName the name of table you want to get
     * @return
     */
    public HTree getTable(TableName tableName){
        return indexer.getHashtable(tableName);
    }

    /**
     * check whether the word is a stop word
     * @param token the word you want to check
     * @return
     */
    public boolean isStopWord(String token) {
        return indexer.isStopWord(token);
    }

    /**
     * stemming the word
     * @param token the word you want to stem
     * @return
     */
    public String stem(String token) {
        return indexer.stem(token);
    }

    /**
     * get the link relationship table
     * @return a table
     */
    /**
     * get the current pages
     * @return the number of pages fetched
     */
    public Integer getCurrentPages() {
        return current_pages;
    }
}
