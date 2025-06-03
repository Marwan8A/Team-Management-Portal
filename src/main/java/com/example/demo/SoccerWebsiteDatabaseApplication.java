package com.example.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class SoccerWebsiteDatabaseApplication {

	public static void main(String[] args) {
		SpringApplication.run(SoccerWebsiteDatabaseApplication.class, args);
	}

	public String index(){
		return "index.html";
	}

}
