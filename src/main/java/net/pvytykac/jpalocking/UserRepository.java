package net.pvytykac.jpalocking;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, String> {

    @Query("SELECT u FROM User u WHERE u.id = :id")
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<User> findForUpdate(String id);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE User u SET u.status = :status WHERE u.id = :id AND u.status != :status")
    int flushUpdateStatusAndClearPersistenceContext(String id, User.Status status);

    @Modifying
    @Query("UPDATE User u SET u.status = :status WHERE u.id = :id AND u.status != :status")
    int updateStatus(String id, User.Status status);

}
