package io.github.sankety;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;

import static org.mockito.Mockito.mockStatic;

class SpringAiRagPipelinesTest {

    @Test
    void mainDelegatesStartupToSpringApplication() {
        String[] args = {"--spring.profiles.active=ollama"};

        try (MockedStatic<SpringApplication> springApplication = mockStatic(SpringApplication.class)) {
            SpringAiRagPipelines.main(args);

            springApplication.verify(() -> SpringApplication.run(SpringAiRagPipelines.class, args));
        }
    }
}