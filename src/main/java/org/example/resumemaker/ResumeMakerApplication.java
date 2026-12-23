package org.example.resumemaker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class ResumeMakerApplication {

    static void main(String[] args) {
        var context = SpringApplication.run(ResumeMakerApplication.class, args);
        System.exit(SpringApplication.exit(context));
    }

}
