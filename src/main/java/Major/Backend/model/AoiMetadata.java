package Major.Backend.model;


import jakarta.persistence.*;
import lombok.Data;
import java.util.Date;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Data
@Entity
@Table(name = "aoi_metadata")
public class AoiMetadata {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long aoiId;
    private String geometry;
    private Date startDate;
    private Date endDate;
    private String changeType;
    private Double minAreaSqm;
    private String status; // "pending", "processing", "completed", "failed"
    private String s1Path;
    private String s2Path;
    @Temporal(TemporalType.TIMESTAMP)
    private Date createdAt = new Date();
	public AoiMetadata() {
		super();
		// TODO Auto-generated constructor stub
	}
	public Long getAoiId() {
		return aoiId;
	}
	public void setAoiId(Long aoiId) {
		this.aoiId = aoiId;
	}
	public String getGeometry() {
		return geometry;
	}
	public void setGeometry(String geometry) {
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
	public String getStatus() {
		return status;
	}
	public void setStatus(String status) {
		this.status = status;
	}
	public String getS1Path() {
		return s1Path;
	}
	public void setS1Path(String s1Path) {
		this.s1Path = s1Path;
	}
	public String getS2Path() {
		return s2Path;
	}
	public void setS2Path(String s2Path) {
		this.s2Path = s2Path;
	}
	public Date getCreatedAt() {
		return createdAt;
	}
	public void setCreatedAt(Date createdAt) {
		this.createdAt = createdAt;
	}
	@Override
	public String toString() {
		return "AoiMetadata [aoiId=" + aoiId + ", geometry=" + geometry + ", startDate=" + startDate + ", endDate="
				+ endDate + ", changeType=" + changeType + ", minAreaSqm=" + minAreaSqm + ", status=" + status
				+ ", s1Path=" + s1Path + ", s2Path=" + s2Path + ", createdAt=" + createdAt + "]";
	}
	public AoiMetadata(Long aoiId, String geometry, Date startDate, Date endDate, String changeType, Double minAreaSqm,
			String status, String s1Path, String s2Path, Date createdAt) {
		super();
		this.aoiId = aoiId;
		this.geometry = geometry;
		this.startDate = startDate;
		this.endDate = endDate;
		this.changeType = changeType;
		this.minAreaSqm = minAreaSqm;
		this.status = status;
		this.s1Path = s1Path;
		this.s2Path = s2Path;
		this.createdAt = createdAt;
	}
    
    
    
}