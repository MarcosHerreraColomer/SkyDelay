package com.skydelay.repository;

import com.skydelay.model.ModelVersion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ModelVersionRepository extends JpaRepository<ModelVersion, Long> {

    Optional<ModelVersion> findFirstByActiveTrue();

    List<ModelVersion> findAllByOrderByVersionDesc();

    @Query("select coalesce(max(m.version), 0) from ModelVersion m")
    int findMaxVersion();

    @Modifying
    @Query("update ModelVersion m set m.active = false")
    void deactivateAll();

    @Modifying
    @Query("update ModelVersion m set m.active = true where m.id = :id")
    void activate(@Param("id") Long id);
}
