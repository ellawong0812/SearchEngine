# COMP4321 Project Group 12 – Web Search Engine

## Overview
This project is a simple web search engine developed using Java. It includes a web interface hosted on an Apache Tomcat server.
[![Demo Video](https://img.shields.io/badge/Demo%20Video-Youtube-green?logo=youtube)](https://youtu.be/7kT7Tma2G3Q)

## Repository Structure
```bash
├── src/
│   ├── main/
│   │   ├── java/                   # backend 
│   │   │   ├── Document/           # Document files
│   │   │   ├── Entity/             # Defines data structures such as Page, Term, and Link entities
│   │   │   ├── Search_Engine/      # Core logic for crawling, indexing, and ranking
│   │   │   └── View/               # Auto Filled Servlet
│   │   ├── resources/
│   │   │   └── Document/           # stopword.txt
│   │   └── webapp/                 # JSP (front-end) and WEB-INF and TestingPages for testing functionalities
│   │       
│
│   └── test/
│       ├── java/
│       │   ├── Search_Engine/      # Unit tests for core search engine components
│      
│
├── pom.xml                         # Maven configuration file for dependencies and build settings
└── .idea/                          # IntelliJ project-specific configuration files
```
---

##  Prerequisites

### Java
- **Java Version**: Java 21
- **JDK**: JDK 21
- **Build Tool**: Maven (used for dependency management)

### Tomcat
- **Version**: Apache Tomcat 10.1.39
- **Download Link**: [Tomcat 10.1.39](https://tomcat.apache.org/download-10.cgi)

---

## Installation & Setup

### 1. Download the Project
Download the source code from the Canvas and extract the ZIP file to your desired location.

Then open the extracted folder(Comp4321_Project_G12) using IntelliJ IDEA Community Edition.

### 2. Compile the Project Using Maven

1. In IntelliJ, open the **Maven** tab on the left panel.
2. Expand the **Plugins** section.
3. Click on **compiler**, then double-click **compiler:compile** to compile the Java classes.
4. Click on **war**, then double-click **war:exploded** to generate the exploded WAR folder.

### 3. Deploy to Tomcat
Copy `Comp4321_Project_G12-1.0-SNAPSHOT` folder from `target` folder and paste it to the `webapps` directory of your Tomcat installation:


### 4. Start the Tomcat Server

```bash
cd /path/to/apache-tomcat-10.1.39/bin
./startup.sh
```

### 5. Access the Application
Open your browser and navigate to:

```
http://localhost:8080/Comp4321_Project_G12-1.0-SNAPSHOT
```

### 6. Stop the Tomcat Server

```bash
./shutdown.sh
```

---
