package com.mepekena.mepe_kena.account;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

interface AddressRepository extends JpaRepository<Address, Long> {
    List<Address> findAllByUserIdOrderById(long userId);

    Optional<Address> findByIdAndUserId(long id, long userId);

    long deleteByIdAndUserId(long id, long userId);
}
