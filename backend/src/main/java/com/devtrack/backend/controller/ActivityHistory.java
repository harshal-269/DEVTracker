package com.devtrack.backend.controller;
import java.util.*;
import java.time.LocalDate;
import org.springframework.jdbc.core.JdbcTemplate;
final class ActivityHistory {
    private ActivityHistory() {}
    static void save(JdbcTemplate jdbc,long id,String platform,String name,Object raw) {
        if (!(raw instanceof List<?> days)) return;
        List<Object[]> batch=new ArrayList<>();
        for(Object item:days) if(item instanceof Map<?,?> d && d.get("date") instanceof String date && d.get("count") instanceof Number count) batch.add(new Object[]{id,platform,name,LocalDate.parse(date),count.intValue()});
        if(!batch.isEmpty()) jdbc.batchUpdate("INSERT INTO activity_days(user_id,platform,username,activity_date,activity_count) VALUES (?,?,?,?,?) ON DUPLICATE KEY UPDATE activity_count=VALUES(activity_count)",batch);
    }
}
