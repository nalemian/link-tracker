package backend.academy.linktracker.scrapper.database;

import org.springframework.boot.test.context.SpringBootTest;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(properties = "app.access-type=ORM")
@Testcontainers
public class DatabaseIntegrationOrmTest extends DatabaseIntegrationTest {}
