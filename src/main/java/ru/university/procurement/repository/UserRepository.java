package ru.university.procurement.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.university.procurement.model.User;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUserName(String userName);

    boolean existsByUserName(String userName);
}