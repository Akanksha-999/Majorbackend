package Major.Backend.controller;

import Major.Backend.model.AoiRequest;
import Major.Backend.service.AoiService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class AoiController {

    @Autowired
    private AoiService aoiService;

    @PostMapping("/submit-aoi")
    public ResponseEntity<?> submitAoi(@RequestBody AoiRequest request) {
        return aoiService.processAoi(request);
    }

    @GetMapping("/status/{aoiId}")
    public ResponseEntity<String> checkStatus(@PathVariable Long aoiId) {
        return aoiService.getStatus(aoiId);
    }
    

}