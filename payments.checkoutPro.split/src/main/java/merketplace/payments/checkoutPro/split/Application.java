package merketplace.payments.checkoutPro.split;

import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import merketplace.payments.checkoutPro.split.repository.UserRepository;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class Application {

    public static void main(String[] args) {
		SpringApplication.run(Application.class, args);
	}

}
