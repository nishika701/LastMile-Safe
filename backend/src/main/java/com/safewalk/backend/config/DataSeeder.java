package com.safewalk.backend.config;

import com.safewalk.backend.model.TrustedContact;
import com.safewalk.backend.model.User;
import com.safewalk.backend.repository.TrustedContactRepository;
import com.safewalk.backend.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final TrustedContactRepository trustedContactRepository;

    public DataSeeder(UserRepository userRepository, TrustedContactRepository trustedContactRepository) {
        this.userRepository = userRepository;
        this.trustedContactRepository = trustedContactRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        User demoUser = userRepository.save(new User("Ananya Verma (Demo Commuter)", "ananya.verma@wintersafewalk.in"));
        trustedContactRepository.save(new TrustedContact(
                demoUser,
                "Rohan Kulkarni",
                "rohan.kulkarni@wintersafewalk.in",
                "+91-98765-43210"
        ));
        trustedContactRepository.save(new TrustedContact(
                demoUser,
                "Priya Sharma",
                "priya.sharma@wintersafewalk.in",
                "+91-98111-22334"
        ));

        log.info("Seeded demo commuter '{}' with 2 trusted contacts.", demoUser.getEmail());
    }
}
