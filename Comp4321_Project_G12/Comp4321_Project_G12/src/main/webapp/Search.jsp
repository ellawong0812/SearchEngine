<%@ page import="java.util.*, Search_Engine.*, Entity.*, jdbm.htree.HTree" %>
<%@ page import="java.net.URLEncoder" %>
<%@ page import="java.nio.charset.StandardCharsets" %>
<%@ page import="java.net.URLDecoder" %>
<!DOCTYPE html>
<html>
<head>
    <title>COMP4321 Search Engine</title>
    <style>
        /* Import Google Fonts */
        @import url('https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;700&display=swap');

        /* Reset and General Styles */
        * {
            margin: 0;
            padding: 0;
            box-sizing: border-box;
            font-family: 'Roboto', sans-serif; /* Use Roboto as the primary font */
        }

        body {
            background: #f8f9fa; /* A clean, light background color */
            min-height: 100vh;
            display: flex;
            flex-direction: column;
            align-items: center;
            padding: 40px 20px;
        }

        .container {
            width: 100%;
            max-width: 1200px;
            padding: 0 20px;
        }

        /* Header Styles */
        h1 {
            color: #343a40; /* Darker color for the heading */
            margin-bottom: 30px;
            font-size: 2.5rem; /* Slightly larger font size */
            text-align: center;
            font-weight: 700; /* Bold font weight */
            letter-spacing: -0.5px; /* Improve readability */
        }

        /* Search Form Styles */
        #searchForm {
            width: 100%;
            padding: 20px;
            border-radius: 10px; /* Less rounded for a modern look */
            background-color: #fff; /* White background for contrast */
            box-shadow: 0 2px 5px rgba(0, 0, 0, 0.1); /* Subtle shadow */
            display: flex;
            flex-direction: column;
            align-items: center;
            margin-bottom: 20px;
            position: relative; /* Add relative positioning */
        }

        .search-input-container {
            display: flex;
            gap: 10px; /* Adjusted gap */
            align-items: center;
            width: 100%;
        }

        input[type="text"] {
            width: 100%;
            padding: 12px 16px; /* Adjusted padding */
            font-size: 1rem; /* Adjusted font size */
            border: 1px solid #ced4da;
            border-radius: 5px; /* Less rounded */
            transition: border-color 0.3s ease;
            color: #495057;
        }

        input[type="text"]:focus {
            outline: none;
            border-color: #007bff; /* Keep focus color */
            box-shadow: 0 0 0 0.2rem rgba(0, 123, 255, 0.25);
        }

        button[type="submit"] {
            background: #007bff;
            color: #fff;
            border: none;
            padding: 12px 24px; /* Adjusted padding */
            font-size: 1rem; /* Adjusted font size */
            border-radius: 5px; /* Less rounded */
            cursor: pointer;
            transition: background-color 0.3s ease;
            font-weight: 500;
            white-space: nowrap;
        }

        button[type="submit"]:hover {
            background: #0056b3;
        }

        /* Keyword Selection Button Styles */
        .button-group {
            display: flex;
            justify-content: center;
            gap: 10px; /* Spacing between buttons */
            margin-bottom: 20px;
        }

        #keywordSelectionButton,
        #QueryHistoryButton {
            background: #28a745;
            color: #fff;
            border: none;
            padding: 10px 20px; /* Adjusted padding */
            font-size: 0.9rem; /* Adjusted font size */
            border-radius: 5px; /* Less rounded */
            cursor: pointer;
            transition: background-color 0.3s ease;
            font-weight: 500;
            white-space: nowrap;
        }

        #keywordSelectionButton:hover,
        #QueryHistoryButton:hover {
            background: #218838;
        }

        /* Search Results Styles */
        .search-results {
            background: #fff;
            border-radius: 5px; /* Less rounded */
            box-shadow: 0 2px 5px rgba(0, 0, 0, 0.1); /* Subtle shadow */
            width: 100%;
            overflow: hidden;
        }

        .result-item {
            padding: 20px; /* Adjusted padding */
            border-bottom: 1px solid #dee2e6;
            transition: background-color 0.2s ease;
        }

        .result-item:last-child {
            border-bottom: none;
        }

        .result-item:hover {
            background: #f8f9fa;
        }

        .result-item h3 {
            margin-bottom: 5px; /* Adjusted margin */
        }

        .result-item a {
            color: #007bff;
            text-decoration: none;
            font-size: 1.1rem; /* Adjusted font size */
            font-weight: 500;
        }

        .result-item a:hover {
            text-decoration: underline;
        }

        /* Add these styles to your existing CSS */
        .title-and-score {
            display: flex;
            align-items: baseline;
            justify-content: space-between;
        }

        .title-and-score h3 {
            margin-bottom: 0;
            flex-grow: 1;
        }

        .title-and-score .score {
            font-size: 0.8rem; /* Adjusted font size */
            color: #6c757d;
            white-space: nowrap;
        }

        .metadata {
            color: #6c757d;
            font-size: 0.8rem; /* Adjusted font size */
            margin-top: 5px; /* Adjusted margin */
        }

        .query-display {
            color: #495057;
            margin-bottom: 10px; /* Adjusted margin */
            font-size: 1rem; /* Adjusted font size */
            text-align: center;
        }

        .query-info {
            color: #545b62;
            margin-bottom: 20px; /* Adjusted margin */
            font-size: 0.85rem; /* Adjusted font size */
            text-align: center;
        }

        /* Keyword Tag Style */
        .keyword-tag {
            display: inline-block;
            background-color: #f0f0f0;
            color: #495057;
            padding: 4px 6px; /* Adjusted padding */
            border-radius: 3px; /* Less rounded */
            margin-right: 4px; /* Adjusted margin */
            margin-bottom: 4px; /* Adjusted margin */
            font-size: 0.75rem; /* Adjusted font size */
        }

        /* Responsive Design */
        @media (max-width: 768px) {
            h1 {
                font-size: 2rem;
                margin-bottom: 20px;
            }

            #searchForm {
                padding: 15px;
                margin-bottom: 15px;
            }

            .search-input-container {
                flex-direction: column;
                gap: 6px; /* Adjusted gap */
            }

            button[type="submit"] {
                width: 100%;
            }

            .button-group {
                flex-direction: column; /* Stack buttons on smaller screens */
                gap: 8px;
            }

            #keywordSelectionButton,
            #QueryHistoryButton {
                width: 100%;
                padding: 10px;
            }

            .result-item {
                padding: 15px;
            }

            .query-info {
                margin-bottom: 15px;
            }
        }

        /* Hit Words Style */
        #hitWords {
            margin-bottom: 10px;
            text-align: center;
        }

        #hitWords .words {
            display: inline-block;
            padding: 5px 8px;
            margin: 2px;
            background-color: #e9ecef;
            border-radius: 4px;
            cursor: pointer;
            font-size: 0.85rem;
            color: #495057;
            transition: background-color 0.3s ease;
        }

        #hitWords .words:hover {
            background-color: #d0d8e0;
        }

        /* Autocomplete List Style */
        #list {
            position: absolute;
            top: 100%; /* Position below the input */
            left: 0;
            width: 100%;
            background-color: #fff;
            border: 1px solid #ccc;
            border-radius: 5px;
            box-shadow: 0 2px 5px rgba(0, 0, 0, 0.1);
            z-index: 1000;
            display: none;
            padding: 0;
            margin-top: 2px;
            box-sizing: border-box; /* Include padding and border in width */
        }

        #list p {
            padding: 8px 12px;
            margin: 0;
            cursor: pointer;
            font-size: 0.9rem;
            color: #495057;
            transition: background-color 0.3s ease;
            word-break: break-word;
        }

        #list p:hover {
            background-color: #f8f9fa;
        }
    </style>
</head>
<body>
    <%
        SearchEngine searchEngine = SearchEngine.getSearchEngine();
    %>
    <div class="container">
        <h1>COMP4321 Search Engine</h1>

        <div id="hitWords">
            <span>Top 5 hit words:</span>
            <%
                Object obj = application.getAttribute("query");
                if(obj!=null){
                    Vector<Hitword> hitWords = (Vector<Hitword>)obj;
                    int length = hitWords.size()>5?5:hitWords.size();
                    for(int i=0;i<length;i++){

            %>
                    <span class="words" onclick="setHitWord('<%=hitWords.get(i).getWord()%>')"><%=hitWords.get(i).getWord()%></span>
            <%
                    }
                }
            %>
        </div>

        <form id="searchForm" method="GET">
            <div class="search-input-container">
                <input type="text" id="query" name="query" placeholder="Enter your search query..." autocomplete="off"
                       value="<%= request.getParameter("query") != null ? request.getParameter("query") : "" %>"
                       required>
                <button type="submit">Search</button>
            </div>
            <div id="list"></div>
        </form>

        <div class="button-group">
            <form action="selectKeyword.jsp" method="GET">
                <button type="submit" id="keywordSelectionButton">Keyword Selection</button>
            </form>
            <form action="QueryHistory.jsp" method="GET">
                <button type="submit" id="QueryHistoryButton">Query History</button>
            </form>
        </div>

        <%-- Search Results Section --%>
        <%
            String query = request.getParameter("query");
            int resultCount = 0; // Declare resultCount outside the if condition
            long searchTime = 0; // Declare searchTime outside the if condition

            if (query != null && !query.trim().isEmpty()) {
                long startTime = System.currentTimeMillis(); // Start timing
                resultCount = 0;

                try {
                    //adding cookie
                    Cookie[] cookies = request.getCookies();
                    boolean exist = false;
                    if(cookies != null) { // Check if cookies is not null
                    for(Cookie cookie : cookies) {
                        if(cookie.getName().equals("query")){

                            //delete the previous cookie
                            cookie.setMaxAge(0);
                            cookie.setPath(request.getContextPath() + "/"); // Match the path
                            String value = URLDecoder.decode(cookie.getValue(), StandardCharsets.UTF_8);
                            response.addCookie(cookie); // Add the cookie back to delete it

                            //add new cookie
                            value = URLEncoder.encode(value + "/" + query, StandardCharsets.UTF_8);
                            Cookie newCookie = new Cookie(cookie.getName(), value);
                            newCookie.setValue(value);
                            newCookie.setPath(request.getContextPath()+"/");
                            newCookie.setMaxAge(60*60*24);
                            response.addCookie(newCookie);
                            exist = true;
                            break; // Add break to exit loop after finding the cookie
                        }
                    }
                    }
                    if(!exist) {
                        Cookie cookie = new Cookie("query", URLEncoder.encode(query, StandardCharsets.UTF_8));
                        cookie.setPath(request.getContextPath()+"/");
                        //allow the history exist for one day
                        cookie.setMaxAge(60*60*24);
                        response.addCookie(cookie);
                    }

                    //query parser
                    QueryParser queryParser = QueryParser.getQueryParser();
                    queryParser.setQuery(query);
                    Vector<String> parsedQuery = queryParser.parse();

                    //store search words to context/application scope
                    Object o = application.getAttribute("query");
                    Vector<Hitword> hitWords;
                    if(o!=null){
                        hitWords = (Vector<Hitword>)o;
                    }
                    else{
                        hitWords = new Vector<>();
                    }

                    for(String str : parsedQuery) {
                        Hitword hit = null;
                        List<Hitword> list = hitWords.stream().filter(w -> w.getWord().equals(str)).toList();
                        if(!list.isEmpty()){
                            hit=list.getFirst();
                        }
                        if(hit!=null){
                            //confirm it must be added to the vector
                            hitWords.remove(hit);
                            hit.setHit(hit.getHit()+1);
                            hitWords.add(hit);
                        }
                        else{
                            hitWords.add(new Hitword(str,1));
                        }
                    }
                    hitWords.sort((h1,h2)->Integer.compare(h2.getHit(), h1.getHit()));
                    application.setAttribute("query", hitWords);

                    //set up search engine
                    searchEngine.setQuery(parsedQuery);
                    LinkedHashMap<Integer, Double> sortedResults = searchEngine.getSortedScoreTableSimilarity();
        %>
                <div class="query-display">
                    Showing results for: <strong><%= query %></strong>
                </div>



                <%  {
                    HTree urlTable = searchEngine.getURLTable();
                    HTree docTable = searchEngine.getDocTable();

                %>

                    <div class="search-results">
                        <% for (Map.Entry<Integer, Double> entry : sortedResults.entrySet()) {
                            Double score = entry.getValue();
                            if (score <= 0) {

                                continue;} // Skip if score is not > 0

                            if (resultCount >= 50) break;
                            Integer docID = entry.getKey();
                            String url = (String) urlTable.get(docID);
                            Documents document = (Documents) docTable.get(url);
                        %>
                            <div class="result-item">

                                <div class="title-and-score">
                                        <h3><a href="<%= url %>"><%= document.title %></a>
                                        <span class="keyword-tag">Score: <%= String.format("%.4f", entry.getValue()) %></span></h3>
                                </div>

                                <div class="metadata">
                                    <div class="url"><strong>Link: </strong><%= url %></div>
                                    <div class="stats">
                                        <strong>Last Modified:</strong> <%= new Date(document.lastModified) %> |
                                        <strong>Size: </strong><%= document.length %> bytes
                                    </div>
                                    <div class="keywords">
                                        <strong>Top Keywords:</strong>
                                        <%
                                            Map<String, Integer> topKeywords = searchEngine.getTopKeywords(docID);
                                            if (topKeywords != null && !topKeywords.isEmpty()) {
                                                int keywordCount = 0;
                                                for (Map.Entry<String, Integer> keywordEntry : topKeywords.entrySet()) {
                                                    if (keywordCount >= 5) break;
                                        %>
                                                    <span class="keyword-tag">
                                                        <%= keywordEntry.getKey() %> (<%= keywordEntry.getValue() %>)
                                                    </span>
                                        <%
                                                    keywordCount++;
                                                }
                                            } else {
                                        %>
                                            <span>No keywords found</span>
                                        <% }
                                        %>
                                        <br>
                                         <%-- Display parent links --%>
                                        <strong>Parent Links:</strong>
                                        <%
                                            Vector<String> parentLinks = searchEngine.getParentLinks(docID);
                                            if(parentLinks != null && !parentLinks.isEmpty()){
                                                for (String parentLink : parentLinks) {
                                                    out.print(parentLink + "<br>");
                                                }
                                            }else{
                                                out.print("No parent links found.");
                                            }
                                        %>

                                        <br>
                                        <%-- Display child links --%>
                                        <strong>Child Links:</strong>
                                        <%
                                            Vector<String> childLinks = searchEngine.getChildLinks(docID);
                                            if(childLinks != null && !childLinks.isEmpty()){
                                                for (String childLink : childLinks) {
                                                    out.print(childLink + "<br>");
                                                }
                                            }else{
                                                out.print("No child links found.");
                                            }
                                        %>
                                    </div>
                                </div>
                            </div>
                        <%
                            resultCount++;
                            }
                        %>
                    </div>
                <% }
                } catch (Exception e) { %>
                    <div class="search-results">
                        <div class="result-item">
                            <p>Error processing your request: <%= e.getMessage() %></p>
                        </div>
                    </div>
                <%
                    e.printStackTrace();
                }
                long endTime = System.currentTimeMillis(); // End timing
                searchTime = endTime - startTime;

        %>
        <%-- The following section must be INSIDE the 'if (query != null && !query.trim().isEmpty())' block --%>
        <br>
        <div class="query-info">
            <% if (resultCount == 0) { %>
                 <div class="search-results">
                     <div class="result-item">
                         <p>No results found for your query.</p>
                     </div>

                 </div>
             <% } %>
             <wbr>
            <p>Total <%= resultCount %> result(s) found in <%= searchTime %> ms</p>
        </div>
        <%
            }
        %>
    </div>
    <script type = text/javascript>
        //using AJAX to show the relative keywords and fill the keywords
        window.onload = function (){
            document.getElementById("query").onkeyup = function(){
                if(this.value !== ""){
                    let request = new XMLHttpRequest();
                    request.onreadystatechange = function(){
                        if(request.readyState === 4){
                            if(request.status >= 200 && request.status <=206){
                                if(request.responseText!=="") {
                                    let json = JSON.parse(request.responseText)
                                    let html = ""
                                    for (let i = 0; i < json.length; i++) {
                                        html += "<p onclick='setList(\"" + json[i].keyword + "\")'>" + json[i].keyword + "</p>"
                                    }
                                    document.getElementById("list").innerHTML = html

                                    document.getElementById("list").style.display = "block"

                                }
                                else{
                                    document.getElementById("list").style.display = "none"
                                }
                            }
                        }
                    }
                    const contextPath = "<%= request.getContextPath() %>";

                    request.open("GET",contextPath+"/AutoFilled?query="+this.value)
                    request.send()
                }else{
                    document.getElementById("list").style.display = "none"
                }
            }
        }
        function setList(keyword){
            document.getElementById("query").value = keyword
            document.getElementById("list").style.display = "none"
        }
        function setHitWord(hitWord){
            document.getElementById("query").value = hitWord;
        }
    </script>
</body>

</html>