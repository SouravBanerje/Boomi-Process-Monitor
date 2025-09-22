package com.example.Boomi_Process_Monitor.repository;

import com.example.Boomi_Process_Monitor.entity.BoomiProcess;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BoomiProcessRepository extends JpaRepository<BoomiProcess, Integer> {

    @Query("SELECT p FROM BoomiProcess p ORDER BY p.processName ASC")
    List<BoomiProcess> findAllOrderByProcessName();

    Optional<BoomiProcess> findByProcessName(String processName);

    @Query("SELECT p.processName FROM BoomiProcess p ORDER BY p.processName ASC")
    List<String> findAllProcessNames();
}
