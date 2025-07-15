package com.thales.genai.controller; // This should be the root package of your project

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;


/**
 * Main entry point for the Spring Boot GenAI Backend application.
 * This class uses the @SpringBootApplication annotation, which is a convenience annotation
 * that adds:
 * - @Configuration: Tags the class as a source of bean definitions for the application context.
 * - @EnableAutoConfiguration: Tells Spring Boot to start adding beans based on classpath settings,
 * other beans, and various property settings. For example, if spring-webmvc is on the classpath,
 * this annotation flags the application as a web application and activates key behaviors
 * such as setting up a DispatcherServlet.
 * - @ComponentScan: Tells Spring to look for other components, configurations, and services
 * in the 'com.thales.genai' package, allowing it to find and register your GenAIController.
 */
@SpringBootApplication
public class GenaiBackendApplication {

    /**
     * The main method that starts the Spring Boot application.
     * @param args Command line arguments passed to the application.
     */
    public static void main(String[] args) {
        // This static method runs the Spring Boot application.
        // It sets up the Spring application context, performs component scanning,
        // and starts the embedded Tomcat server (since spring-boot-starter-web is included).
        SpringApplication.run(GenaiBackendApplication.class, args);
    }

}
