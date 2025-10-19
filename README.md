# NL2SQL: Natural Language to SQL Converter

A powerful web application that converts natural language queries into SQL statements using AI, allowing users to interact with SQLite databases through simple English questions. Built with Spring Boot (Java) backend, Python AI integration via Groq API, and a responsive HTML/CSS/JS frontend.

## Overview

NL2SQL bridges the gap between human language and database querying by leveraging advanced AI models to translate natural language questions into executable SQL queries. The application supports SQLite database uploads, automatic schema extraction, AI-powered query generation, and result visualization, all while maintaining a query history for auditing and reuse.

The system consists of:
- **Backend**: Spring Boot application handling file uploads, database operations, and RESTful APIs
- **AI Integration**: Python scripts interfacing with Groq AI API for natural language processing
- **Frontend**: Static web interface for user interaction
- **Database**: PostgreSQL for storing query history, SQLite for user-uploaded databases

## Features

### NL2SQL Query Conversion
- **Spring Boot Application**: Core backend built with Spring Boot 3.5.6, Java 21
- **AI-Powered Conversion**: Integrates with Groq AI API through Python scripts to generate SQL from natural language
- **Advanced SQL Support**: Handles complex queries including JOINs, subqueries, aggregations, window functions, and conditional expressions
- **Fallback Handling**: Robust error handling for AI API failures and invalid queries

### Database Management
- **SQLite File Uploads**: Supports .db, .sqlite, and .xlsx file formats for database uploads
- **Schema Extraction**: Automatically extracts and displays database schemas including table structures and column types
- **Query Execution**: Executes generated SQL queries on uploaded SQLite databases
- **Result Formatting**: Returns query results as JSON for easy frontend consumption
- **History Persistence**: Stores all queries and results in PostgreSQL for audit trails

### Web Interface
- **Responsive Design**: Clean, modern UI built with HTML, CSS (Tailwind CSS), and vanilla JavaScript
- **Step-by-Step Workflow**: Guided interface for file upload → schema view → query input → results display
- **Real-time Feedback**: Live status updates and error handling
- **Query History**: Interactive history panel showing past queries with timestamps

### AI Integration
- **Groq API**: Uses Groq's Llama 3.1-8B model for fast, accurate SQL generation
- **Python Bridge**: Seamless integration between Java backend and Python AI scripts
- **Prompt Engineering**: Optimized prompts with database schema context and examples
- **Error Recovery**: Graceful handling of API failures with user-friendly messages

### Backend Services
- **Spring Boot Framework**: RESTful APIs with Spring Web
- **JPA Persistence**: Data persistence using Spring Data JPA with PostgreSQL
- **File Handling**: Secure file upload and storage services
- **Database Operations**: Specialized services for SQLite schema extraction and query execution
- **AI Query Processing**: Service layer for coordinating AI API calls and SQL validation

## Architecture

The application follows a layered architecture with clear separation of concerns:

```
┌─────────────────┐
│   Frontend      │  HTML/CSS/JS (Static)
│   (Browser)     │
└─────────────────┘
         │
    HTTP Requests
         │
┌─────────────────┐
│   Controllers   │  Spring Boot REST APIs
│   (Java)        │
└─────────────────┘
         │
┌─────────────────┐
│   Services      │  Business Logic Layer
│   (Java)        │  - FileService
│                 │  - DatabaseService
│                 │  - AIQueryService
│                 │  - SchemaExtractorService
│                 │  - SQLExecutorService
└─────────────────┘
         │
┌─────────────────┐
│   AI Layer      │  Python Scripts
│   (Python)      │  - groq_api.py
└─────────────────┘
         │
┌─────────────────┐
│   Databases     │  PostgreSQL (History)
│                 │  SQLite (User Data)
└─────────────────┘
```

### Process Flow

```mermaid
flowchart TD
    A[User Opens Web Interface] --> B[Upload SQLite Database File]
    B --> C[File Upload to /api/upload]
    C --> D[FileService Saves File]
    D --> E[Extract Schema via /api/schema]
    E --> F[SchemaExtractorService Processes Schema]
    F --> G[Display Schema in UI]
    G --> H[User Enters Natural Language Query]
    H --> I[Send Query to /api/query]
    I --> J[AIQueryService Calls Python Script]
    J --> K[Python groq_api.py Builds Prompt]
    K --> L[Call Groq AI API]
    L --> M{API Success?}
    M -->|Yes| N[Receive Generated SQL]
    M -->|No| O[Return Error Message]
    N --> P[Validate SQL with JSQLParser]
    P --> Q[Execute SQL on SQLite DB]
    Q --> R[SQLExecutorService Returns Results]
    R --> S[Format Results as JSON]
    S --> T[Save Query to PostgreSQL History]
    T --> U[Return Results to Frontend]
    U --> V[Display SQL Query & Results]
    V --> W[Update Query History]
    O --> X[Display Error in UI]
```

## Installation

### Prerequisites
- Java 21 or higher
- Maven 3.6+
- Python 3.8+
- PostgreSQL database
- Groq API key

### Backend Setup
1. Clone the repository:
   ```bash
   git clone <repository-url>
   cd nl2sql
   ```

2. Configure PostgreSQL:
   - Create a PostgreSQL database for query history
   - Update `src/main/resources/application.properties` with your database credentials

3. Set up Groq API:
   - Obtain API key from [Groq Console](https://console.groq.com/)
   - Create `.env` file in `python/` directory:
     ```
     GROQ_API_KEY=your_api_key_here
     ```

4. Install Python dependencies:
   ```bash
   cd python
   pip install -r requirements.txt
   cd ..
   ```

5. Build and run the application:
   ```bash
   mvn clean install
   mvn spring-boot:run
   ```

The application will start on `http://localhost:8080`

### Frontend
The frontend is served statically by Spring Boot from `src/main/resources/static/`. No additional setup required.

## Usage

1. **Access the Application**: Open `http://localhost:8080` in your browser

2. **Upload Database**: Click "Choose File" and select a SQLite (.db, .sqlite) or Excel (.xlsx) file

3. **View Schema**: After upload, the database schema will be displayed showing tables and columns

4. **Enter Query**: Type your natural language question in the text area (e.g., "Show all employees with salary greater than 50000")

5. **Generate & Execute**: Click "Generate & Execute SQL" to process your query

6. **View Results**: See the generated SQL query and tabular results

7. **Query History**: Scroll down to view past queries with timestamps

### Example Queries
- "List all customers from New York"
- "Show total sales by product category"
- "Find employees hired in the last year"
- "Calculate average order value per customer"

## API Endpoints

### File Upload
- `POST /api/upload` - Upload database file
  - Body: Multipart form data with `file` parameter
  - Returns: File path string

### Schema Extraction
- `POST /api/schema` - Extract database schema
  - Body: `{"databasePath": "path/to/database"}`
  - Returns: `{"schema": "formatted schema text"}`

### Query Processing
- `POST /api/query` - Convert NL to SQL and execute
  - Body: `{"naturalQuery": "user question", "databasePath": "path/to/database"}`
  - Returns: `{"sqlQuery": "generated SQL", "resultJson": "query results"}`

### Query History
- `GET /api/history` - Retrieve query history
  - Returns: Array of query history objects with timestamp, NL query, and SQL

## Configuration

### Application Properties
Key configuration in `application.properties`:
- `spring.datasource.url` - PostgreSQL connection URL
- `spring.datasource.username` - Database username
- `spring.datasource.password` - Database password
- `spring.jpa.hibernate.ddl-auto` - JPA DDL mode (update/create)

### AI Configuration
- Model: Llama 3.1-8B Instant via Groq API
- Temperature: 0.3 for consistent SQL generation
- Max tokens: 200 for query length limits

## Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

### Development Guidelines
- Follow Spring Boot best practices
- Write unit tests for new services
- Update documentation for API changes
- Ensure Python scripts handle errors gracefully

## License

This project is licensed under the MIT License - see the LICENSE file for details.

## Technologies Used

- **Backend**: Spring Boot 3.5.6, Java 21, Spring Data JPA
- **Database**: PostgreSQL, SQLite, JDBC
- **AI**: Groq API, Python 3.8+
- **Frontend**: HTML5, CSS3, JavaScript (ES6+), Tailwind CSS
- **Build**: Maven, Spring Boot Maven Plugin
- **Libraries**: Jackson (JSON), JSQLParser, Apache POI, Lombok
