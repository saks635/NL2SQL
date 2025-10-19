from dotenv import load_dotenv
import os
import requests
import sys

load_dotenv()

GROQ_API_KEY = os.getenv("GROQ_API_KEY")
if not GROQ_API_KEY:
    raise ValueError("GROQ_API_KEY environment variable is not set. Please set it in your .env file.")

def call_groq(prompt):
    """
    Sends a prompt to the Groq API and returns the generated SQL query.
    """
    url = "https://api.groq.com/openai/v1/chat/completions"
    headers = {
        "Authorization": f"Bearer {GROQ_API_KEY}",
        "Content-Type": "application/json"
    }
    data = {
        "model": "llama-3.1-8b-instant",
        "messages": [
            {
                "role": "system",
                "content": "You are an expert SQL query generator. Generate only the SQL query without any explanations."
            },
            {
                "role": "user",
                "content": prompt
            }
        ],
        "max_tokens": 200,
        "temperature": 0.3
    }

    response = requests.post(url, headers=headers, json=data)

    if response.status_code == 200:
        result = response.json()
        return result["choices"][0]["message"]["content"].strip()
    else:
        raise Exception(f"Groq API error: {response.status_code} - {response.text}")

def build_prompt(natural_query, schema):
    return "You are an expert SQL generator. Follow these rules:\n" + \
           "1. Generate SQL for MySQL/PostgreSQL.\n" + \
           "2. Return only SQL, no explanations.\n" + \
           "3. Support:\n" + \
           "   - Simple SELECTs\n" + \
           "   - Multi-table JOINs (INNER, LEFT, RIGHT, FULL OUTER)\n" + \
           "   - Nested subqueries in WHERE, FROM, or SELECT\n" + \
           "   - Aggregations with GROUP BY and HAVING\n" + \
           "   - Window functions (ROW_NUMBER(), RANK(), LEAD(), LAG())\n" + \
           "   - Conditional expressions (CASE WHEN ... THEN ... ELSE ... END)\n" + \
           "   - Ordering (ORDER BY), LIMIT, OFFSET, pagination\n" + \
           "4. Use table aliases for readability.\n" + \
           "5. Escape strings properly.\n" + \
           "6. Always end SQL with a semicolon.\n\n" + \
           "Database Schema:\n" + schema + "\n\n" + \
           "Example queries:\n" + \
           "\"Show top 5 artists with most albums\"\n" + \
           "-> \n" + \
           "SELECT ar.Name, COUNT(a.AlbumId) AS AlbumCount\n" + \
           "FROM Artist ar\n" + \
           "JOIN Album a ON a.ArtistId = ar.ArtistId\n" + \
           "GROUP BY ar.Name\n" + \
           "ORDER BY AlbumCount DESC\n" + \
           "LIMIT 5;\n\n" + \
           "Now, generate SQL for this natural language query:\n" + natural_query

if __name__ == "__main__":
    if len(sys.argv) < 3:
        print("Usage: python groq_api.py <natural_query> <schema>")
        sys.exit(1)

    natural_query = sys.argv[1]
    schema = sys.argv[2]

    prompt = build_prompt(natural_query, schema)

    try:
        sql = call_groq(prompt)
        print(sql)
    except Exception as e:
        print(f"Error: {e}")
        sys.exit(1)
