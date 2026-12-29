package com.mfslab.topaz.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mfslab.topaz.model.Settings;

public interface SettingsRepository extends JpaRepository<Settings, String> {
}
