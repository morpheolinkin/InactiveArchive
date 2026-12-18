package com.escola.inactivearchive;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@ActiveProfiles("dev")
@TestPropertySource(properties = "app.admin.password=senha-apenas-para-teste")
class InactiveArchiveApplicationTests {

    @Test
    void contextLoads() {
    }

}
