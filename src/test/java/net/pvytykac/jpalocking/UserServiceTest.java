package net.pvytykac.jpalocking;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiFunction;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Slf4j
class UserServiceTest {

    @Container
    @ServiceConnection
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:18");

    @Autowired
    UserService userService;

    @Test
    @Timeout(5L)
    void onlyOneTransactionUpdatesStatusWhenRowLocked() {
        var updates = runUserUpdateInMultipleThreadsReturningUpdateCount(userService::lockAndUpdateStatus);
        assertThat(updates).isEqualTo(1);
    }

    @Test
    @Timeout(5L)
    void multipleTransactionsMayUpdateStatusWhenRowNotLocked() {
        var updates = runUserUpdateInMultipleThreadsReturningUpdateCount(userService::crossFingersAndUpdateStatus);
        assertThat(updates).isGreaterThanOrEqualTo(1);
    }

    int runUserUpdateInMultipleThreadsReturningUpdateCount(BiFunction<String, User.Status, Boolean> updateFunction) {
        var concurrency = 8;
        var barrier = new CyclicBarrier(concurrency);
        var startedCounter = new AtomicInteger(0);
        var finishedCounter = new AtomicInteger(0);
        var updateCounter = new AtomicInteger(0);

        var user = userService.createUser(User.builder()
                .status(User.Status.ACTIVE)
                .name("user")
                .build());

        var threads = IntStream.range(0, concurrency)
                .mapToObj(ix -> new Thread(() -> {
                    try {
                        barrier.await();
                        startedCounter.incrementAndGet();
                        if (updateFunction.apply(user.getId(), User.Status.DELETED)) {
                            log.info("Thread '{}' has updated the status", ix);
                            updateCounter.incrementAndGet();
                        }
                        finishedCounter.incrementAndGet();
                    } catch (BrokenBarrierException | InterruptedException ex) {
                        throw new RuntimeException(ex);
                    }
                }))
                .toList();

        threads.forEach(Thread::start);
        threads.forEach(thread -> {
            try {
                thread.join();
            } catch (InterruptedException ex) {
                throw new RuntimeException(ex);
            }
        });

        assertThat(startedCounter).hasValue(concurrency);
        assertThat(finishedCounter).hasValue(concurrency);

        return updateCounter.get();
    }

    private Stream<BiFunction<String, User.Status, Boolean>> updateMethods() {
        return Stream.of(
                userService::lockAndUpdateStatus,
                userService::crossFingersAndUpdateStatus
        );
    }

}