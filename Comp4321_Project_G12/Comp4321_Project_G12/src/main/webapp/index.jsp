<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="Search_Engine.*,Entity.*, jdbm.htree.HTree"%>
<html>
<head>
    <title>Initialize Search Engine</title>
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
            background: #e9ecef; /* A softer background color */
            min-height: 100vh;
            display: flex;
            flex-direction: column;
            align-items: center;
            justify-content: center;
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
            font-size: 2.75rem; /* Slightly larger font size */
            text-align: center;
            font-weight: 700; /* Bold font weight */
            letter-spacing: -0.5px; /* Improve readability */
        }

        button[type="submit"] {
            background: #007bff; /* Bootstrap primary color */
            color: #fff;
            border: none;
            padding: 14px 30px;
            font-size: 1.1rem;
            border-radius: 6px;
            cursor: pointer;
            transition: background-color 0.3s ease;
            font-weight: 500;
            white-space: nowrap;
        }

        button[type="submit"]:hover {
            background: #0056b3; /* Darker shade on hover */
        }

        .Initialization-container {
            width: 100%;
            display: flex;
            justify-content: center; /* Centers the button horizontally */
            margin-bottom: 20px; /* Add some space below the button */
        }
    </style>
</head>
<body>
    <div class="container">
        <h1>Initialize Search Engine</h1>
        <div class="Initialization-container">
            <form action="Search.jsp" method="GET">
                <button type="submit" id="InitializationButton">Initialize</button>
            </form>
        </div>
    </div>

</body>
</html>
