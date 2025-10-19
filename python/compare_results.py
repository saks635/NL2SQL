import subprocess
import sys
import json
import os

def run_java_service(natural_query, schema):
    """
    Calls the Java Spring Boot service to generate SQL.
    Assumes the service is running on localhost:8080.
    """
    import requests

    url = "http://localhost:8080/api/query"
    payload = {
        "naturalQuery": natural_query,
        "databasePath": "test.db"  # Assuming a default path
    }

    try:
        response = requests.post(url, json=payload)
        if response.status_code == 200:
            data = response.json()
            return data.get("sqlQuery", "")
        else:
            return f"Error: {response.status_code} - {response.text}"
    except Exception as e:
        return f"Error calling Java service: {e}"

def run_python_service(natural_query, schema):
    """
    Calls the Python Groq API service to generate SQL.
    """
    try:
        result = subprocess.run(
            [sys.executable, "python/groq_api.py", natural_query, schema],
            capture_output=True,
            text=True,
            cwd=os.getcwd()
        )
        if result.returncode == 0:
            return result.stdout.strip()
        else:
            return f"Error: {result.stderr.strip()}"
    except Exception as e:
        return f"Error running Python service: {e}"

def compare_sql_queries(java_sql, python_sql):
    """
    Compares the SQL queries from Java and Python services.
    Returns a comparison result.
    """
    java_clean = java_sql.strip().lower().replace(" ", "").replace("\n", "")
    python_clean = python_sql.strip().lower().replace(" ", "").replace("\n", "")

    if java_clean == python_clean:
        return "Both services generated identical SQL queries."
    else:
        return "Services generated different SQL queries."

def select_best_query(java_sql, python_sql, natural_query, schema):
    """
    Selects the best SQL query based on some criteria.
    For simplicity, prefer the one that is not the fallback.
    """
    fallback = "select 1 as 'no matching query found';"

    java_lower = java_sql.strip().lower()
    python_lower = python_sql.strip().lower()

    if java_lower == fallback and python_lower != fallback:
        return python_sql, "Python service"
    elif python_lower == fallback and java_lower != fallback:
        return java_sql, "Java service"
    elif java_lower != fallback and python_lower != fallback:
        # Both are valid, prefer the shorter one or Java by default
        if len(java_sql) <= len(python_sql):
            return java_sql, "Java service (shorter)"
        else:
            return python_sql, "Python service (shorter)"
    else:
        return java_sql, "Both fallback (Java selected)"

def main():
    if len(sys.argv) < 3:
        print("Usage: python compare_results.py <natural_query> <schema>")
        sys.exit(1)

    natural_query = sys.argv[1]
    schema = sys.argv[2]

    print(f"Natural Query: {natural_query}")
    print(f"Schema: {schema[:100]}...")  # Truncate for display

    java_sql = run_java_service(natural_query, schema)
    python_sql = run_python_service(natural_query, schema)

    print(f"\nJava Service SQL: {java_sql}")
    print(f"Python Service SQL: {python_sql}")

    comparison = compare_sql_queries(java_sql, python_sql)
    print(f"\nComparison: {comparison}")

    best_sql, source = select_best_query(java_sql, python_sql, natural_query, schema)
    print(f"\nSelected Best SQL: {best_sql}")
    print(f"Source: {source}")

    # Output as JSON for easy parsing
    result = {
        "natural_query": natural_query,
        "java_sql": java_sql,
        "python_sql": python_sql,
        "comparison": comparison,
        "best_sql": best_sql,
        "source": source
    }

    print("\nJSON Output:")
    print(json.dumps(result, indent=2))

if __name__ == "__main__":
    main()
