package com.coffeemachine.repository;

import com.coffeemachine.entity.MaquinaStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MaquinaStatusRepository extends JpaRepository<MaquinaStatus, Long> {

}
