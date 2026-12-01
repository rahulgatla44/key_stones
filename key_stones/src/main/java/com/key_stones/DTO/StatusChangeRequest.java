package com.key_stones.DTO;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StatusChangeRequest {
	
	public String status;
	public String note;
	

}
