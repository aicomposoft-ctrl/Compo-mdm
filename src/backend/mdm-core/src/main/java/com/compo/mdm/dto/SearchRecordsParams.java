package com.compo.mdm.dto;

import lombok.Data;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Data
public class SearchRecordsParams {
    private String search;
    private String status = "active"; // active, deleted, all
    private String sort = "createdAt";
    private String order = "desc"; // asc, desc
    private int page = 0;
    private int size = 20;
    private Map<String, Map<String, String>> filters = new HashMap<>();
    private UUID categoryId; // Фильтрация по категории таксономии
    private Boolean includeChildren = true; // Включать записи из подкатегорий

    public void validate() {
        if (size > 100) {
            size = 100;
        }
        if (size < 1) {
            size = 20;
        }
        if (page < 0) {
            page = 0;
        }
        if (!order.equalsIgnoreCase("asc") && !order.equalsIgnoreCase("desc")) {
            order = "desc";
        }
        if (status == null || (!status.equals("active") && !status.equals("deleted") && !status.equals("all"))) {
            status = "active";
        }
    }
}
