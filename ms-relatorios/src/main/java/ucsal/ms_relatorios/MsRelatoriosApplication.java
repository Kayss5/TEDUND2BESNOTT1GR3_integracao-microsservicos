package ucsal.ms_relatorios;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Porta 8088. Chamado somente pelo API Gateway.
@SpringBootApplication
public class MsRelatoriosApplication {

	public static void main(String[] args) {
		SpringApplication.run(MsRelatoriosApplication.class, args);
	}

}
