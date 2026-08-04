package com.anisnap.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;

@RestController
@RequestMapping("/api/v1/anisnap")
@CrossOrigin(origins = "*")
public class AnimeSnapController {

    private final RestTemplate restTemplate;

    @Value("${PYTHON_WORKER_URL:http://localhost:5000}")
    private String pythonWorkerUrl;

    public AnimeSnapController(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @PostMapping(value = "/analyze", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> analyzeSnapshots(@RequestParam("files") List<MultipartFile> files) {

        // Strict 2 to 4 files guardrail rule
        if (files == null || files.size() < 2 || files.size() > 4) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "You must upload between 2 and 4 images."));
        }

        List<Map<String, Object>> responseList = new ArrayList<>();

        for (MultipartFile file : files) {
            Map<String, Object> itemResult = new HashMap<>();

            // 1. Query Trace.moe Free API
            Map<String, Object> traceMoeData = queryTraceMoe(file);
            itemResult.put("traceMoe", traceMoeData);

            // 2. Query Python HuggingFace Vision Microservice
            String aiStyle = queryPythonWorker(file);
            itemResult.put("aiStyleAnalysis", aiStyle);

            responseList.add(itemResult);
        }

        return ResponseEntity.ok(Map.of("status", "success", "results", responseList));
    }

    private Map<String, Object> queryTraceMoe(MultipartFile file) {
        try {
            String url = "https://api.trace.moe/search";
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.IMAGE_JPEG);

            HttpEntity<byte[]> requestEntity = new HttpEntity<>(file.getBytes(), headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(url, requestEntity, Map.class);

            if (response.getBody() != null && response.getBody().containsKey("result")) {
                List<Map<String, Object>> results = (List<Map<String, Object>>) response.getBody().get("result");
                if (!results.isEmpty()) {
                    return results.get(0);
                }
            }
        } catch (Exception e) {
            return Map.of("error", "Trace.moe error: " + e.getMessage());
        }
        return Map.of("info", "No match found");
    }

    private String queryPythonWorker(MultipartFile file) {
        try {
            String url = pythonWorkerUrl + "/analyze-style";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);

            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", new ByteArrayResource(file.getBytes()) {
                @Override
                public String getFilename() {
                    return file.getOriginalFilename();
                }
            });

            HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(url, requestEntity, Map.class);

            if (response.getBody() != null) {
                return (String) response.getBody().get("style_description");
            }
        } catch (Exception e) {
            return "AI Style Microservice unavailable: " + e.getMessage();
        }
        return "Analysis completed.";
    }
}