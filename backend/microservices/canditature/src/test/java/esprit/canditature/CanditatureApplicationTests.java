package esprit.canditature;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// pas d'enregistrement Eureka pendant les tests
@SpringBootTest(properties = "eureka.client.enabled=false")
class CanditatureApplicationTests {

    @Test
    void contextLoads() {
    }
}
