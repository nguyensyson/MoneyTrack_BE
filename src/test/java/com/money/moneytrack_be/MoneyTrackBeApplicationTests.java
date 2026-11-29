package com.money.moneytrack_be;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** Uses src/test/resources/application-test.properties (in-memory H2) instead of MySQL. */
@SpringBootTest
@ActiveProfiles("test")
class MoneyTrackBeApplicationTests {

    @Test
    void contextLoads() {
    }

}
