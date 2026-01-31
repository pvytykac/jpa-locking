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

    public boolean flushContextUpdateStatusAndClearContext(String id, Status status) {
        log.info("Flushing persistence context, updating status of user '{}' to '{}' and then clearing persitence context",
                id, status);

        return userRepository.flushUpdateStatusAndClearPersistenceContext(id, status) > 0L;
    }

    public boolean updateStatusWithoutFirstSelecting(String id, Status status) {
        log.info("Updating status of user '{}' to '{}' without selecting first", id, status);

        return userRepository.updateStatus(id, status) > 0L;
    }

    private boolean updateStatus(Supplier<Optional<User>> userSupplier, Status status) {
        return userSupplier.get().filter(u -> u.getStatus() != status).map(user -> {
            user.setStatus(status);
            userRepository.save(user);
            return true;
        }).orElse(false);
    }
}
