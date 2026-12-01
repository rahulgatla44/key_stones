package com.key_stones.Entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "status_change")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StatusChangeRequest {
	
	 @Id
	 @GeneratedValue(strategy = GenerationType.IDENTITY)
	 private Long id;
	 
	 private String status;
	 private String note;
	public Long getId() {
		return id;
	}
	public void setId(Long id) {
		this.id = id;
	}
	public String getStatus() {
		return status;
	}
	public void setStatus(String status) {
		this.status = status;
	}
	public String getNote() {
		return note;
	}
	public void setNote(String note) {
		this.note = note;
	}
	 
	 
	 

}
