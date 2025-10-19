# Python NL2SQL Comparison Service

This directory contains Python scripts for comparing NL2SQL query generation between Java Spring Boot and Groq API services.

## Setup

1. **Install Dependencies:**
   ```bash
   pip install -r requirements.txt
   ```

2. **Configure API Key:**
   - Copy `.env.example` to `.env`
   - Add your Groq API key: `GROQ_API_KEY=your_actual_key_here`

3. **Run Comparison:**
   ```bash
   python compare_results.py "Show all users" "Table: users\n- id (INTEGER)\n- name (VARCHAR)\n- email (VARCHAR)"
   ```

## Files

- `groq_api.py` - Groq API integration for SQL generation
- `compare_results.py` - Main comparison script
- `requirements.txt` - Python dependencies
- `.env` - Environment variables (API keys)
- `.env.example` - Template for environment variables
- `.gitignore` - Git ignore rules

## Usage

The comparison service:
1. Calls both Java and Python services with the same natural query and schema
2. Compares the generated SQL queries
3. Selects the best result based on predefined criteria
4. Outputs results in both human-readable and JSON formats

## Security

- Never commit `.env` file to version control
- Keep API keys secure and rotate regularly
- Use environment variables for all sensitive configuration
