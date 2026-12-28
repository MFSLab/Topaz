package com.selekode.topaz.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.selekode.topaz.utils.Constants;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Service
public class UpdateAppService {

    @Value("${app.version}")
    private String currentVersion;

    private final String UPDATE_URL = Constants.LATEST_VERSION_TOPAZ;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public Map<String, Object> checkUpdate() {
        Map<String, Object> result = new HashMap<>();
        try {
            RestTemplate restTemplate = new RestTemplate();
            String rawBody = restTemplate.getForObject(UPDATE_URL, String.class);
            JsonNode latestVersionNode = rawBody != null ? objectMapper.readTree(rawBody) : null;
            String latestVersion = latestVersionNode != null ? latestVersionNode.path("topaz").asText() : null;

            boolean updateAvailable = isCurrentVersionLatest(currentVersion, latestVersion);

            result.put("updateAvailable", updateAvailable);
            result.put("currentVersion", currentVersion);
            result.put("latestVersion", latestVersion);
        } catch (Exception e) {
            e.printStackTrace();
            result.put("updateAvailable", false);
            result.put("error", "No se pudo verificar la actualización");
        }
        return result;
    }

    public boolean isCurrentVersionLatest(String currentVersion, String latestVersion){
        boolean isCurrentVersionLatest = false;

        String[] currentVersionParts = currentVersion.trim().split("\\.");
        String[] latestVersionParts = latestVersion.trim().split("\\.");

        int currentMajorVersion = currentVersionParts.length > 0 ? Integer.parseInt(currentVersionParts[0]) : 0;
        int currentMinorVersion = currentVersionParts.length > 1 ? Integer.parseInt(currentVersionParts[1]) : 0;
        int currentPatchVersion = currentVersionParts.length > 2 ? Integer.parseInt(currentVersionParts[2]) : 0;

        int latestMajorVersion = latestVersionParts.length > 0 ? Integer.parseInt(latestVersionParts[0]) : 0;
        int latestMinorVersion = latestVersionParts.length > 1 ? Integer.parseInt(latestVersionParts[1]) : 0;
        int latestPatchVersion = latestVersionParts.length > 2 ? Integer.parseInt(latestVersionParts[2]) : 0;

        if (latestMajorVersion == currentMajorVersion
        && latestMinorVersion == currentMinorVersion
        && latestPatchVersion == currentPatchVersion) {
            isCurrentVersionLatest = true;
        }

        return isCurrentVersionLatest;
    }
}