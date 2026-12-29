package com.mfslab.topaz.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.mfslab.topaz.model.InnerWorkTag;

@Repository
public interface InnerWorkTagRepository extends JpaRepository<InnerWorkTag, Long> {
	// Spring will generate the implementation automatically
	// You can add custom queries here later if needed
}
