package com.pakskiy.smpp.repository;

import com.pakskiy.smpp.model.SmppClientEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SmppClientRepository extends JpaRepository<SmppClientEntity, Long> {
    Optional<SmppClientEntity> findByName(String name);

    Optional<SmppClientEntity> findByIdAndName(long id, String name);

    List<SmppClientEntity> findBySmscNameOrderByCreatedAtAsc(String smscName);
    List<SmppClientEntity> findAllByOrderBySmscNameAsc();

    List<SmppClientEntity> findByNameIn(List<String> names);
}
