package Major.Backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import Major.Backend.config.GeeConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import com.google.auth.oauth2.ServiceAccountCredentials;
import com.google.auth.oauth2.GoogleCredentials;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@Service
public class GeeService {
    
    @Autowired
    private GeeConfig geeConfig;
    
    // Updated API URL for Earth Engine v1
    private static final String GEE_API_URL = "https://earthengine.googleapis.com/v1alpha/projects/{project}/image:computePixels";
    private static final String GEE_SCOPE = "https://www.googleapis.com/auth/earthengine";
    
    private final ObjectMapper objectMapper = new ObjectMapper();
    private String accessToken;
    private long tokenExpiryTime;
    
    private String getAccessToken() throws IOException {
        if (accessToken == null || System.currentTimeMillis() > tokenExpiryTime) {
            ClassPathResource resource = new ClassPathResource(geeConfig.getServiceAccountKey());
            
            GoogleCredentials credentials = ServiceAccountCredentials.fromStream(
                resource.getInputStream())
                .createScoped(Collections.singletonList(GEE_SCOPE));
            
            credentials.refreshIfExpired();
            accessToken = credentials.getAccessToken().getTokenValue();
            tokenExpiryTime = System.currentTimeMillis() + 3600 * 1000;
        }
        return accessToken;
    }
    
    public String fetchSentinel1Data(String geometry, String startDate, String endDate, boolean applyLeeFilter, String jobId) {
        try {
            String accessToken = getAccessToken();
            
            // Build the Earth Engine expression correctly
            String expression = buildSentinel1Expression(geometry, startDate, endDate, applyLeeFilter);
            
            Map<String, Object> requestPayload = new HashMap<>();
            requestPayload.put("expression", expression);
            requestPayload.put("fileFormat", "GEO_TIFF");
            
            // Correct grid format without 'crs' field
            Map<String, Object> grid = new HashMap<>();
            grid.put("dimensions", Map.of("width", 1024, "height", 1024));
            requestPayload.put("grid", grid);
            
            String response = makeGeeApiRequest(requestPayload, accessToken);
            
            String filename = "sentinel1_" + jobId + "_" + System.currentTimeMillis() + ".tif";
            return processGeeResponse(response, filename);
            
        } catch (Exception e) {
            throw new RuntimeException("Failed to fetch Sentinel-1 data: " + e.getMessage(), e);
        }
    }
    
    public String fetchSentinel2Data(String geometry, String startDate, String endDate, boolean medianComposite, String jobId) {
        try {
            String accessToken = getAccessToken();
            
            String expression = medianComposite ? 
                buildSentinel2MedianExpression(geometry, startDate, endDate) : 
                buildSentinel2SingleExpression(geometry, endDate);
            
            Map<String, Object> requestPayload = new HashMap<>();
            requestPayload.put("expression", expression);
            requestPayload.put("fileFormat", "GEO_TIFF");
            
            Map<String, Object> grid = new HashMap<>();
            grid.put("dimensions", Map.of("width", 1024, "height", 1024));
            requestPayload.put("grid", grid);
            
            String response = makeGeeApiRequest(requestPayload, accessToken);
            
            String filename = "sentinel2_" + jobId + "_" + System.currentTimeMillis() + ".tif";
            return processGeeResponse(response, filename);
            
        } catch (Exception e) {
            throw new RuntimeException("Failed to fetch Sentinel-2 data: " + e.getMessage(), e);
        }
    }
    
    private String buildSentinel1Expression(String geometry, String startDate, String endDate, boolean applyLeeFilter) {
        // Build the Earth Engine expression as a string
        StringBuilder expr = new StringBuilder();
        expr.append("var collection = ee.ImageCollection('COPERNICUS/S1_GRD')");
        expr.append(".filterDate('").append(startDate).append("', '").append(endDate).append("')");
        expr.append(".filter(ee.Filter.listContains('transmitterReceiverPolarisation', 'VV'))");
        expr.append(".filter(ee.Filter.listContains('transmitterReceiverPolarisation', 'VH'))");
        expr.append(".filter(ee.Filter.eq('instrumentMode', 'IW'))");
        expr.append(".select(['VV', 'VH'])");
        expr.append(".mean();");
        
        expr.append("var image = collection.clip(ee.Geometry(").append(geometry).append("));");
        
        if (applyLeeFilter) {
            expr.append("image = image.focal_mean(50, 'circle', 'meters');");
        }
        
        expr.append("image;");
        
        return expr.toString();
    }
    
    private String buildSentinel2MedianExpression(String geometry, String startDate, String endDate) {
        StringBuilder expr = new StringBuilder();
        expr.append("var collection = ee.ImageCollection('COPERNICUS/S2_SR')");
        expr.append(".filterDate('").append(startDate).append("', '").append(endDate).append("')");
        expr.append(".filter(ee.Filter.lt('CLOUDY_PIXEL_PERCENTAGE', 20))");
        expr.append(".median();");
        
        expr.append("var image = collection.clip(ee.Geometry(").append(geometry).append("));");
        expr.append("image.select(['B4', 'B3', 'B2', 'B8']);");
        
        return expr.toString();
    }
    
    private String buildSentinel2SingleExpression(String geometry, String date) {
        StringBuilder expr = new StringBuilder();
        expr.append("var collection = ee.ImageCollection('COPERNICUS/S2_SR')");
        expr.append(".filterDate('").append(date).append("')");
        expr.append(".filter(ee.Filter.lt('CLOUDY_PIXEL_PERCENTAGE', 10))");
        expr.append(".first();");
        
        expr.append("var image = collection.clip(ee.Geometry(").append(geometry).append("));");
        expr.append("image.select(['B4', 'B3', 'B2', 'B8']);");
        
        return expr.toString();
    }
    
    private String makeGeeApiRequest(Map<String, Object> payload, String accessToken) throws IOException {
        String jsonPayload = objectMapper.writeValueAsString(payload);
        
        System.out.println("📤 GEE Request URL: " + GEE_API_URL.replace("{project}", geeConfig.getProject()));
        System.out.println("📤 GEE Request Body: " + jsonPayload);
        
        String urlStr = GEE_API_URL.replace("{project}", geeConfig.getProject());
        URL url = new URL(urlStr);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Authorization", "Bearer " + accessToken);
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setDoOutput(true);
        
        try (OutputStream os = connection.getOutputStream()) {
            byte[] input = jsonPayload.getBytes(StandardCharsets.UTF_8);
            os.write(input, 0, input.length);
        }
        
        int responseCode = connection.getResponseCode();
        if (responseCode != 200) {
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(connection.getErrorStream(), StandardCharsets.UTF_8))) {
                StringBuilder error = new StringBuilder();
                String responseLine;
                while ((responseLine = br.readLine()) != null) {
                    error.append(responseLine.trim());
                }
                throw new IOException("GEE API error " + responseCode + ": " + error.toString());
            }
        }
        
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
            StringBuilder response = new StringBuilder();
            String responseLine;
            while ((responseLine = br.readLine()) != null) {
                response.append(responseLine.trim());
            }
            return response.toString();
        }
    }
    
    private String processGeeResponse(String response, String filename) throws IOException {
        Map<String, Object> responseMap = objectMapper.readValue(response, Map.class);
        String downloadUrl = (String) responseMap.get("url");
        
        if (downloadUrl == null) {
            throw new IOException("No download URL in GEE response");
        }
        
        String outputDir = "C:/data/imagery/";
        Files.createDirectories(Paths.get(outputDir));
        
        String outputPath = outputDir + filename;
        downloadFileFromUrl(downloadUrl, outputPath);
        
        return outputPath;
    }
    
    private void downloadFileFromUrl(String fileUrl, String outputPath) throws IOException {
        URL url = new URL(fileUrl);
        File outputFile = new File(outputPath);
        outputFile.getParentFile().mkdirs();
        
        try (InputStream in = url.openStream();
             FileOutputStream fos = new FileOutputStream(outputFile)) {
            byte[] buffer = new byte[8192];
            int bytesRead;
            long totalBytes = 0;
            
            while ((bytesRead = in.read(buffer)) != -1) {
                fos.write(buffer, 0, bytesRead);
                totalBytes += bytesRead;
            }
            
            System.out.println("✅ Downloaded " + totalBytes + " bytes to " + outputPath);
        }
    }
}