package com.example.nl2sql;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(exclude = {
    org.springframework.ai.model.vertexai.autoconfigure.gemini.VertexAiGeminiChatAutoConfiguration.class
})
public class Nl2sqlApplication {

	public static void main(String[] args) {
		SpringApplication.run(Nl2sqlApplication.class, args);
	}

}
