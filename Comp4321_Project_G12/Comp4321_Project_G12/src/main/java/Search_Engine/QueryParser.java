package Search_Engine;

import jdbm.htree.HTree;
import org.htmlparser.util.ParserException;

import java.io.IOException;
import java.util.StringTokenizer;
import java.util.Vector;

public class QueryParser {
    private static QueryParser queryParser;
    private SearchEngine searchEngine;
    private String query;

    private QueryParser() throws ParserException, IOException {
        searchEngine = SearchEngine.getSearchEngine();
    }

    public static QueryParser getQueryParser() throws ParserException, IOException {
        if(queryParser == null) {
            queryParser = new QueryParser();
        }
        return queryParser;
    }

    public void setQuery(String query) {
        this.query = query;
    }

    /**
     * parse the query(need support phrase " ")
     * @return a list of words
     */
    public Vector<String> parse() throws IOException {
        Vector<String> v = new Vector<>();

        Spider spider = Spider.getSpider();

        //delimit the query by space and double quote
        StringTokenizer st = new StringTokenizer(query, " \"", true);
        boolean inPhrase = false;
        StringBuilder phrase = new StringBuilder();

        while (st.hasMoreTokens()) {
            String token = st.nextToken();
            token = token.toLowerCase();

            //stopword and stemming
            if (spider.isStopWord(token)) {
                continue;
            }
            if (!token.equals(" ") && !token.equals("\""))
                token = spider.stem(token);

            //if the token is a double quote, then we are either starting or ending a phrase
            if (token.equals("\""))
            {
                //flip the inPhrase flag to indicate that we are either starting or ending a phrase
                inPhrase = !inPhrase;

                if (!inPhrase)
                {
                    v.add(phrase.toString().trim());
                    phrase = new StringBuilder();
                }
            }
            else if (inPhrase)
            {
                phrase.append(token);
            }
            else if (!token.equals(" "))
            {
                v.add(token.trim());
            }
        }

        return new Vector<>(v.stream().filter(s -> !s.isEmpty()).toList());
    }

    public void matchAndDisplay() throws IOException, ParserException {
        Vector<String> v = parse();
        searchEngine.setQuery(v);
    }
}
