package fr.biblio.emprunts;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "evenements.relais.actif=false")
class EmpruntsServiceApplicationTests {

	@Test
	void contextLoads() {
	}

}
