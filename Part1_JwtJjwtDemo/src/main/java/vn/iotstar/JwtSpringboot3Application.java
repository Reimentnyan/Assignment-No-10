package vn.iotstar;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;
import vn.iotstar.entity.User;
import vn.iotstar.repository.UserRepository;

@SpringBootApplication
public class JwtSpringboot3Application {
    public static void main(String[] args) {
        SpringApplication.run(JwtSpringboot3Application.class, args);
    }

    @Bean
    CommandLineRunner seed(UserRepository userRepository, PasswordEncoder encoder) {
        return args -> {
            if (userRepository.findByEmail("trungnh@hcmute.edu.vn").isEmpty()) {
                User u = new User();
                u.setFullName("Nguyễn Hữu Trung");
                u.setEmail("trungnh@hcmute.edu.vn");
                u.setImages("/images/avatar.svg");
                u.setPassword(encoder.encode("123456"));
                userRepository.save(u);
            }
        };
    }
}
