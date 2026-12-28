package com.meetflow.auth.infra;

import java.util.UUID;

import com.meetflow.auth.domain.User;
import com.meetflow.auth.domain.UserRepository;

import org.springframework.data.repository.Repository;

interface JpaUserRepository extends Repository<User, UUID>, UserRepository {
}
