package com.example.nl2sql.repository;

import com.example.nl2sql.model.QueryHistory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QueryHistoryRepository extends JpaRepository<QueryHistory, Long> {
}

