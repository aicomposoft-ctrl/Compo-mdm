package com.compo.mdm.dto;

import lombok.Data;

@Data
public class UpdateSavedFilterRequest {
    
    private String name;
    
    private String description;
    
    private SearchRecordsParams filters;
    
    private Boolean isShared;
}
