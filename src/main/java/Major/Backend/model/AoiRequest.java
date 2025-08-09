package Major.Backend.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.Data;
import java.util.Date;

@Data
public class AoiRequest {
    private JsonNode geometry; // Changed from String to JsonNode
   // private Date startDate;
    //private Date endDate;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private Date startDate;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private Date endDate;

    
    private String changeType;
    private Double minAreaSqm;
	public JsonNode getGeometry() {
		return geometry;
	}
	public void setGeometry(JsonNode geometry) {
		this.geometry = geometry;
	}
	public Date getStartDate() {
		return startDate;
	}
	public void setStartDate(Date startDate) {
		this.startDate = startDate;
	}
	public Date getEndDate() {
		return endDate;
	}
	public void setEndDate(Date endDate) {
		this.endDate = endDate;
	}
	public String getChangeType() {
		return changeType;
	}
	public void setChangeType(String changeType) {
		this.changeType = changeType;
	}
	public Double getMinAreaSqm() {
		return minAreaSqm;
	}
	public void setMinAreaSqm(Double minAreaSqm) {
		this.minAreaSqm = minAreaSqm;
	}
	public AoiRequest(JsonNode geometry, Date startDate, Date endDate, String changeType, Double minAreaSqm) {
		super();
		this.geometry = geometry;
		this.startDate = startDate;
		this.endDate = endDate;
		this.changeType = changeType;
		this.minAreaSqm = minAreaSqm;
	}
	public AoiRequest() {
		super();
		// TODO Auto-generated constructor stub
	}
    
}