package org.example.supperapp;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles("test")
@SpringBootTest(properties = "spring.profiles.active=test")
class SupperAppApplicationTests {

    @Test
    void contextLoads() {
    }

}
