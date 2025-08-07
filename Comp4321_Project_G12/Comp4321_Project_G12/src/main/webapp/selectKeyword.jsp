<%@ page import="java.util.*, Search_Engine.*, Entity.*, jdbm.htree.HTree, java.net.URLEncoder" %>
<!DOCTYPE html>
<html>
<head>
    <title>Keyword Selection</title>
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
            display: grid;
            grid-template-columns: repeat(auto-fit, minmax(150px, 1fr)); /* Flexible grid */
            gap: 10px;
            margin-bottom: 20px;
            overflow: auto; /* Enable scrolling */
            max-height: 400px; /* Adjust as needed */
        }

        .keyword-item {
            display: flex;
            align-items: center;
            background-color: #f9f9f9;
            padding: 10px 12px; /* Slightly larger padding */
            border-radius: 6px;
            font-size: 0.9rem;
            transition: background-color 0.3s ease; /* Hover effect */
            border: 1px solid #ddd; /* Subtle border */
            word-break: break-word; /* Key addition: Break long words */
        }

        .keyword-item:hover {
            background-color: #eee; /* Slightly darker hover */
        }

        .keyword-item input[type="checkbox"] {
            margin-right: 8px;
        }

        /* Submit Button */
        #keywordSubmit {
            background: #007bff;
            color: #fff;
            border: none;
            padding: 12px 24px; /* Slightly smaller padding */
            font-size: 1rem; /* Adjust font size */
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
            bottom: 20px; /* Adjust position as needed */
            right: 20px; /* Adjust position as needed */
            background: #555;
            color: #fff;
            border: none;
            padding: 8px 12px;
            font-size: 0.8rem;
            border-radius: 4px;
            cursor: pointer;
            transition: background-color 0.3s ease, opacity 0.3s ease;
            z-index: 10; /* Ensure it's on top */
            opacity: 0; /* Hidden by default */
            visibility: hidden; /* Hidden by default */
        }

        #scrollToBottom:hover {
            background: #333;
        }

        #scrollToBottom.visible {
            opacity: 1; /* Visible when class "visible" is added */
            visibility: visible; /* Visible when class "visible" is added */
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
                grid-template-columns: repeat(auto-fit, minmax(120px, 1fr)); /* Adjust for smaller screens */
            }

            #scrollToBottom {
                bottom: 10px;
                right: 10px;
            }
        }

        /* Back Button Styles */
        .button-container {
            width: 100%;
            display: flex;
            justify-content: space-between; /* Align items to each end */
            align-items: center;
            margin-bottom: 20px;
        }

        .back-button {
            background: #6c757d; /* Gray color */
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
            background: #5a6268; /* Darker gray on hover */
        }
    </style>

    <script>
        function scrollToBottom() {
            window.scrollTo({
                top: document.documentElement.scrollHeight,
                behavior: 'smooth' // For a smooth scrolling effect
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

            document.getElementById('combinedQuery').value = selectedKeywords.join(" "); // Join with a space
            document.getElementById('keywordForm').submit();
        }
    </script>
</head>
<body>
    <div class="container">



        <h1>Keyword Selection</h1>

        <form id="keywordForm" method="GET" action="Search.jsp">
            <input type="hidden" id="combinedQuery" name="query" value="">  <!-- Hidden input for combined query -->
            <div class="keyword-list">
                <%
                    SearchEngine searchEngine = SearchEngine.getSearchEngine();
                    Set<String> allKeywords = searchEngine.getAllIndexedKeywords();
                    if (allKeywords != null) {
                        for (String keyword : allKeywords) {
                %>
                            <label class="keyword-item">
                                <input type="checkbox" name="query" value="<%= keyword %>">
                                <%= keyword %>
                            </label>
                <%
                        }
                    } else {
                %>
                    <p>No keywords found in the index.</p>
                <%
                    }
                %>
            </div>

            <div class="button-container">
                <button type="button" id="keywordSubmit" onclick="submitKeywords()">Search with Selected Keywords</button>

                <button type="submit" class="back-button" formaction="Search.jsp">Back</button>
            </div>


        </form>

    </div>
</body>
</html>