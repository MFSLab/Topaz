package com.mfslab.topaz.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.mfslab.topaz.model.EntryEncryptionKey;

@Repository
public interface EntryEncryptionRepository extends JpaRepository<EntryEncryptionKey, Long> {

}
