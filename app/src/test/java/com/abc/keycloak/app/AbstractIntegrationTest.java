package com.abc.keycloak.app;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
abstract class AbstractIntegrationTest {
}
