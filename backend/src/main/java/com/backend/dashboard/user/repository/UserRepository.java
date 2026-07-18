package com.backend.dashboard.user.repository;

import com.backend.dashboard.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, String> {

	Optional<User> findByEmailAndInstancia(String email, String instancia);

	Optional<User> findByEmail(String email);
}
