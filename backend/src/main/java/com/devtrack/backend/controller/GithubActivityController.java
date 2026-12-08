package com.devtrack.backend.controller;

import com.devtrack.backend.dto.ApiResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.core.ParameterizedTypeReference;
import java.net.http.HttpClient;
import java.time.*;
import java.util.*;

@RestController
@RequestMapping("/api/analytics/github")
public class GithubActivityController {
    private final JdbcTemplate jdbc;
    private final RestClient http;
    private final String token;
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(GithubActivityController.class);
    private record Entry(Instant expires, Map<String,Object> data) {}
    private final Map<String,Entry> cache = new LinkedHashMap<>();
    public GithubActivityController(JdbcTemplate jdbc, @Value("${GITHUB_TOKEN:}") String token) {
        this.jdbc=jdbc; this.token=token.strip();
        var factory=new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build());
        factory.setReadTimeout(Duration.ofSeconds(8));
        http=RestClient.builder().requestFactory(factory).build();
    }
    @GetMapping("/activity")
    public ApiResponse<Map<String,Object>> activity(Authentication auth) {
        var rows=jdbc.queryForList("SELECT github_username FROM developer_preferences WHERE user_id=?",Long.parseLong(auth.getName()));
        if(rows.isEmpty() || !(rows.getFirst().get("github_username") instanceof String name) || name.isBlank()) return ApiResponse.success("Activity",Map.of("status","not_connected"));
        if(!name.matches("[A-Za-z0-9-]{1,39}")) return ApiResponse.success("Activity",Map.of("status","unavailable"));
        var result=load(name);
        if ("ok".equals(result.get("calendarStatus"))) ActivityHistory.save(jdbc, Long.parseLong(auth.getName()), "github", name, result.get("days"));
        return ApiResponse.success("Activity",result);
    }
    private synchronized Map<String,Object> load(String name) {
        String key=name.toLowerCase(Locale.ROOT);
        Instant now=Instant.now();
        var old=cache.get(key);
        if(old!=null && old.expires().isAfter(now)) return old.data();
        Map<String,Object> result=new LinkedHashMap<>();
        result.put("username",name);
        result.put("calendarStatus",token.isBlank()?"not_configured":"unavailable");
        result.put("eventsStatus","unavailable");
        try {
            var request=http.get().uri("https://api.github.com/users/{name}/events/public?per_page=100",name).header("User-Agent","DEVTracker").header("Accept","application/vnd.github+json");
            if(!token.isBlank()) request.header("Authorization","Bearer "+token);
            var events=request.retrieve().body(new ParameterizedTypeReference<List<Map<String,Object>>>(){});
            if(events!=null) {
                List<Map<String,Object>> safe=new ArrayList<>();
                for(var e:events) if(e.get("type") instanceof String type && e.get("created_at") instanceof String date && e.get("repo") instanceof Map<?,?> repo && repo.get("name") instanceof String repository) safe.add(Map.of("type",type,"date",date,"repository",repository));
                result.put("events",safe); result.put("eventsStatus","ok");
            }
        } catch(org.springframework.web.client.RestClientResponseException ex) { log.warn("GitHub events HTTP {}", ex.getStatusCode().value()); } catch(RuntimeException ex) { log.warn("GitHub events failed: {}", ex.getClass().getSimpleName()); }
        if(!token.isBlank()) try {
            String query="query($login:String!){user(login:$login){contributionsCollection{contributionCalendar{totalContributions weeks{contributionDays{date contributionCount}}}}}}";
            var response=http.post().uri("https://api.github.com/graphql").header("Authorization","Bearer "+token).header("User-Agent","DEVTracker").contentType(org.springframework.http.MediaType.APPLICATION_JSON).body(Map.of("query",query,"variables",Map.of("login",name))).retrieve().body(new ParameterizedTypeReference<Map<String,Object>>(){});
            if(response!=null && !response.containsKey("errors") && response.get("data") instanceof Map<?,?> data && data.get("user") instanceof Map<?,?> user && user.get("contributionsCollection") instanceof Map<?,?> collection && collection.get("contributionCalendar") instanceof Map<?,?> calendar && calendar.get("weeks") instanceof List<?> weeks) {
                List<Map<String,Object>> days=new ArrayList<>();
                for(Object w:weeks) if(w instanceof Map<?,?> week && week.get("contributionDays") instanceof List<?> list) for(Object d:list) if(d instanceof Map<?,?> day && day.get("date") instanceof String date && day.get("contributionCount") instanceof Number count) days.add(Map.of("date",date,"count",count.intValue()));
                if(!days.isEmpty()) {result.put("days",days);result.put("calendarStatus","ok");}
            }
        } catch(org.springframework.web.client.RestClientResponseException ex) { log.warn("GitHub calendar HTTP {}", ex.getStatusCode().value()); } catch(RuntimeException ex) { log.warn("GitHub calendar failed: {}", ex.getClass().getSimpleName()); }
        result.put("status","ok");result.put("fetchedAt",Instant.now().toString());
        cache.entrySet().removeIf(e->!e.getValue().expires().isAfter(now));
        if(cache.size()<500) cache.put(key,new Entry(now.plusSeconds("ok".equals(result.get("calendarStatus")) && "ok".equals(result.get("eventsStatus")) ? 900 : 60),result));
        return result;
    }
}
