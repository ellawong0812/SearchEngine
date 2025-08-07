<%@ page import="java.util.*, Search_Engine.*, Entity.*, jdbm.htree.HTree, java.net.URLEncoder" %>
<%@ page import="java.net.URLDecoder" %>
<%@ page import="java.nio.charset.StandardCharsets" %>
<!DOCTYPE html>
<html>
<head>
    <title>Query History</title>  <!-- Changed title for clarity -->
    <style>
        /* Google Fonts */
        @import url('https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;700&display=swap');

        /* General Styles */
        * {
            margin: 0;
            padding: 0;
            box-sizing: border-box;
            font-family: 'Roboto', sans-serif;
        }

        body {
            background: #f4f4f4;
            min-height: 100vh;
            display: flex;
            flex-direction: column;
            align-items: center;
            padding: 40px 20px;
        }

        .container {
            width: 100%;
            max-width: 960px; /* Adjusted for a cleaner look */
            padding: 0 20px;
        }

        h1 {
            color: #333;
            margin-bottom: 30px;
            font-size: 2.5rem;
            text-align: center;
            font-weight: 700;
        }

        /* Form Styles */
        #keywordForm {
            width: 100%;
            background: #fff;
            padding: 30px;
            border-radius: 8px;
            box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1); /* Softer shadow */
            margin-bottom: 30px;
            position: relative; /* For absolute positioning of the scroll button */
        }

        .keyword-list {
            display: flex;
            flex-direction: column; /* Stack items vertically */
            gap: 10px;
            margin-bottom: 20px;
            max-height: 300px; /* Limit height for scrolling */
            overflow-y: auto;   /* Enable vertical scrolling */
            padding: 10px;      /* Add some padding inside the scrollable area */
            border: 1px solid #ddd; /* Optional: Add a border for visual clarity */
        }

        .keyword-item {
            display: flex;
            align-items: center; /* Vertically center checkbox and text */
            background-color: #f9f9f9;
            padding: 10px 12px;
            border-radius: 6px;
            font-size: 0.9rem;
            transition: background-color 0.3s ease;
            border: 1px solid #ddd;
            word-break: break-word; /* Allow long words to break */
            width: 100%;          /* Make each item take full width */
        }

        .keyword-item:hover {
            background-color: #eee;
        }

        .keyword-item input[type="checkbox"] {
            margin-right: 8px;
        }

        /* Submit Button */
        #keywordSubmit {
            background: #007bff;
            color: #fff;
            border: none;
            padding: 12px 24px;
            font-size: 1rem;
            border-radius: 6px;
            cursor: pointer;
            transition: background-color 0.3s ease;
            font-weight: 500;
            white-space: nowrap;
        }

        #keywordSubmit:hover {
            background: #0056b3;
        }

        /* Scroll to Bottom Button */
        #scrollToBottom {
            position: fixed;
            bottom: 20px;
            right: 20px;
            background: #555;
            color: #fff;
            border: none;
            padding: 8px 12px;
            font-size: 0.8rem;
            border-radius: 4px;
            cursor: pointer;
            transition: background-color 0.3s ease, opacity 0.3s ease;
            z-index: 10;
            opacity: 0;
            visibility: hidden;
        }

        #scrollToBottom:hover {
            background: #333;
        }

        #scrollToBottom.visible {
            opacity: 1;
            visibility: visible;
        }

        /* Responsive Layout */
        @media (max-width: 768px) {
            h1 {
                font-size: 2rem;
                margin-bottom: 20px;
            }

            #keywordForm {
                padding: 20px;
                margin-bottom: 20px;
            }

           .keyword-list {
                /* Keep the vertical stacking on smaller screens */
                max-height: 300px; /* Adjust for smaller screens */
            }

            #scrollToBottom {
                bottom: 10px;
                right: 10px;
            }
        }

         /* Button Container Styles */
        .button-container {
            width: 100%;
            display: flex;
            justify-content: space-between;
            align-items: center;
            margin-bottom: 20px;
        }

        /* Back Button Styles */
        .back-button {
            background: #6c757d;
            color: #fff;
            border: none;
            padding: 10px 20px;
            font-size: 1rem;
            border-radius: 6px;
            cursor: pointer;
            transition: background-color 0.3s ease;
            font-weight: 500;
            white-space: nowrap;
        }

        .back-button:hover {
            background: #5a6268;
        }

        /* No Query Style */
        .no-query-message {
            font-style: italic;
            color: #888;
        }
    </style>

    <script>
        function scrollToBottom() {
            window.scrollTo({
                top: document.documentElement.scrollHeight,
                behavior: 'smooth'
            });
        }

        window.addEventListener('scroll', function() {
            const scrollToBottomButton = document.getElementById('scrollToBottom');
            if (window.scrollY + window.innerHeight < document.documentElement.scrollHeight) {
                scrollToBottomButton.classList.add('visible');
            } else {
                scrollToBottomButton.classList.remove('visible');
            }
        });

        function submitKeywords() {
            var selectedKeywords = [];
            var checkboxes = document.querySelectorAll('input[name="query"]:checked');
            for (var i = 0; i < checkboxes.length; i++) {
                selectedKeywords.push(checkboxes[i].value);
            }

            document.getElementById('combinedQuery').value = selectedKeywords.join(" ");
            document.getElementById('keywordForm').submit();
        }
    </script>
</head>
<body>
<div class="container">

    <h1>Query History</h1>

    <form id="keywordForm" method="GET" action="Search.jsp">
        <input type="hidden" id="combinedQuery" name="query" value="">
        <div class="keyword-list">
            <%
                Cookie[] cookies = request.getCookies();
                boolean exist = false;
                if (cookies != null) { // Check if cookies is not null
                    for (Cookie cookie : cookies) {
                        if (cookie.getName().equals("query")) {
                            String value = URLDecoder.decode(cookie.getValue(), StandardCharsets.UTF_8);
                            String[] split = value.split("/");

                            // Convert the array to a Set to remove duplicates
                            Set<String> uniqueSet = new HashSet<>();
                            Collections.addAll(uniqueSet, split);

                            // Convert the Set back to an array
                            String[] unique = uniqueSet.toArray(new String[0]);
                            for (String keyword : unique) {
            %>
            <label class="keyword-item">
                <input type="checkbox" name="query" value="<%= keyword %>">
                <%= keyword %>
            </label>
            <%
                            }
                            exist = true;
                            break;  // Exit loop after processing the query cookie
                        }
                    }
                }
                if (!exist) {
            %>
            <p class="no-query-message">No query found in the history data.</p>
            <%
                }
            %>
        </div>
        <div class="button-container">
            <button type="button" id="keywordSubmit" onclick="submitKeywords()">Search with History Keywords</button>
            <button type="submit" class="back-button" formaction="Search.jsp">Back</button>
        </div>
    </form>

</div>
</body>
</html>