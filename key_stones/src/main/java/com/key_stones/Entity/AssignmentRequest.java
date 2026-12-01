package com.key_stones.Entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "assignment_request")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssignmentRequest {
	
	 @Id
	 @GeneratedValue(strategy = GenerationType.IDENTITY)
	 private Long id;
	 
	 private Long technicianId;
	 

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public Long getTechnicianId() {
		return technicianId;
	}

	public void setTechnicianId(Long technicianId) {
		this.technicianId = technicianId;
	}

	
	 
	 
	 

}
