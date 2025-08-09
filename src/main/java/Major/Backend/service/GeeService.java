package Major.Backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class GeeService {
    private final ObjectMapper mapper = new ObjectMapper();
    private static final Logger log = LoggerFactory.getLogger(GeeService.class);

    public String fetchAndPreprocess(String geometryJson, String startDate, 
            String endDate, boolean includeS2) {
try {
// Create the input structure
Map<String, Object> input = new LinkedHashMap<>();
input.put("geometry", mapper.readValue(geometryJson, Map.class));
input.put("start_date", startDate);
input.put("end_date", endDate);
input.put("include_s2", includeS2);

String jsonInput = mapper.writeValueAsString(input);
log.info("Sending to Python: {}", jsonInput);

// Prepare process builder
ProcessBuilder pb = new ProcessBuilder(
"python",
"src/main/resources/scripts/gee_processor.py"
);

// Redirect stderr to a separate stream
pb.redirectErrorStream(false);

Process p = pb.start();

// Write input to process stdin
try (OutputStreamWriter writer = new OutputStreamWriter(p.getOutputStream())) {
writer.write(jsonInput);
writer.flush();
}

// Read stdout (JSON response)
StringBuilder output = new StringBuilder();
try (BufferedReader reader = new BufferedReader(
new InputStreamReader(p.getInputStream()))) {
String line;
while ((line = reader.readLine()) != null) {
output.append(line);
}
}

// Read stderr (debug logs)
StringBuilder errorOutput = new StringBuilder();
try (BufferedReader errorReader = new BufferedReader(
new InputStreamReader(p.getErrorStream()))) {
String line;
while ((line = errorReader.readLine()) != null) {
errorOutput.append(line).append("\n");
}
}

// Log Python debug output
if (errorOutput.length() > 0) {
log.debug("Python debug output:\n{}", errorOutput);
}

// Wait for completion
if (!p.waitFor(3, TimeUnit.MINUTES)) {
p.destroy();
throw new RuntimeException("Python script timeout");
}

if (p.exitValue() != 0) {
throw new RuntimeException("Python script failed: " + errorOutput);
}

return output.toString();

} catch (Exception e) {
throw new RuntimeException("GEE processing failed: " + e.getMessage(), e);
}
}
}