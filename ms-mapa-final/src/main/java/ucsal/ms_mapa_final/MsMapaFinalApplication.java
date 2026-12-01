package ucsal.ms_mapa_final;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// http://localhost:8087/api/mapa-final?semestre=2027.1 (direto) ou pelo API Gateway na porta 8080
@SpringBootApplication
public class MsMapaFinalApplication {

	public static void main(String[] args) {
		SpringApplication.run(MsMapaFinalApplication.class, args);
	}

}
