package py.edu.facitec.pinv01_267.pinv01_267_ws;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

@SpringBootTest
@ActiveProfiles("contract")
@EnabledIfSystemProperty(named = "contract.integration", matches = "true")
class Pinv01_267WsApplicationTests {

	@Test
	void contextLoads() {
	}

}
