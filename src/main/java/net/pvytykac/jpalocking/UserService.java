package net.pvytykac.jpalocking;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.pvytykac.jpalocking.User.Status;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.function.Supplier;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;

    public User createUser(User user) {
        log.info("Creating user '{}'", user);

        return userRepository.save(user);
    }

    public boolean lockAndUpdateStatus(String id, Status status) {
        log.info("Locking and updating status of user '{}' to '{}'", id, status);

        return updateStatus(() -> userRepository.findForUpdate(id), status);
    }

    public boolean crossFingersAndUpdateStatus(String id, Status status) {
        log.info("Crossing my fingers and updating status of user '{}' to '{}'", id, status);

        return updateStatus(() -> userRepository.findById(id), status);
    }

    private boolean updateStatus(Supplier<Optional<User>> userSupplier, Status status) {
        return userSupplier.get().filter(u -> u.getStatus() != status).map(user -> {
            user.setStatus(status);
            userRepository.save(user);
            return true;
        }).orElse(false);
    }
}
