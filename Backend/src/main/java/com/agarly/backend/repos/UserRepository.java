package com.agarly.backend.repos;

import com.agarly.backend.models.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;

@Repository
public interface UserRepository extends JpaRepository<User,Long> {

    @EntityGraph(attributePaths = "profile")
    User findByUsername(String username);

    User findByEmail(String email);

    Boolean existsByUsername(String username);

    Boolean existsByEmail(String email);

    void deleteById(Long id);

    @Modifying(clearAutomatically = true)
    @Query("UPDATE User u SET u.walletBalance = u.walletBalance - :amount WHERE u.id = :userId AND u.walletBalance >= :amount")
    int deductWalletBalance(@Param("userId") Long userId, @Param("amount") BigDecimal amount);

    //updating and deleting to be implemented later
}
