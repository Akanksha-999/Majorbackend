package Major.Backend.service;

import Major.Backend.model.AoiMetadata;
import Major.Backend.model.AoiRequest;
import Major.Backend.repository.AoiRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.text.SimpleDateFormat;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
public class AoiService {
    private final AoiRepository aoiRepository;
    private final GeeService geeService;
    private final ObjectMapper mapper = new ObjectMapper();

    @Autowired
    public AoiService(AoiRepository aoiRepository, GeeService geeService) {
        this.aoiRepository = aoiRepository;
        this.geeService = geeService;
    }

    public ResponseEntity<String> processAoi(AoiRequest request) {
        AoiMetadata metadata = new AoiMetadata();
        try {
            // 1. Store initial metadata
            metadata.setGeometry(mapper.writeValueAsString(request.getGeometry()));
            metadata.setStartDate(request.getStartDate());
            metadata.setEndDate(request.getEndDate());
            metadata.setChangeType(request.getChangeType());
            metadata.setMinAreaSqm(request.getMinAreaSqm());
            metadata.setStatus("processing");
            aoiRepository.save(metadata);

            String geeResponse = geeService.fetchAndPreprocess(
            	    mapper.writeValueAsString(request.getGeometry()),
            	    new SimpleDateFormat("yyyy-MM-dd").format(request.getStartDate()),
            	    new SimpleDateFormat("yyyy-MM-dd").format(request.getEndDate()),
            	    request.getChangeType().equals("both")
            	);

            // 3. Process response
            JsonNode json = mapper.readTree(geeResponse);
            if (json.has("error")) {
                throw new RuntimeException("GEE: " + json.get("error").asText());
            }

            // 4. Store results
            metadata.setS1Path(json.get("s1").asText());
            metadata.setS2Path(json.has("s2") ? json.get("s2").asText() : null);
            metadata.setStatus("completed");
            aoiRepository.save(metadata);

            // 5. Return success
            return ResponseEntity.ok(mapper.writeValueAsString(Map.of(
                "status", "completed",
                "s1Url", metadata.getS1Path(),
                "s2Url", metadata.getS2Path() != null ? metadata.getS2Path() : "N/A",
                "aoiId", metadata.getAoiId()
            )));

        } catch (Exception e) {
            metadata.setStatus("failed");
            metadata.setS1Path("ERROR: " + e.getMessage());
            aoiRepository.save(metadata);
            return ResponseEntity.status(500)
                .body("Error: " + e.getMessage());
        }
    }

    public ResponseEntity<String> getStatus(Long aoiId) {
        return aoiRepository.findById(aoiId)
            .map(metadata -> ResponseEntity.ok(
                "Status: " + metadata.getStatus() + 
                (metadata.getS1Path() != null ? "\nS1: " + metadata.getS1Path() : "") +
                (metadata.getS2Path() != null ? "\nS2: " + metadata.getS2Path() : "")
            ))
            .orElse(ResponseEntity.notFound().build());
    }
}