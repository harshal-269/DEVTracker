package com.devtrack.backend.controller;

import com.devtrack.backend.dto.ApiResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.core.ParameterizedTypeReference;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {
    private final JdbcTemplate jdbc;
    private final RestClient http;
    private final String githubToken;
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(AnalyticsController.class);
    private final Map<String, Cached> cache = new ConcurrentHashMap<>();
    private record Cached(long expires, Map<String,Object> data) {}
    public AnalyticsController(JdbcTemplate jdbc, @org.springframework.beans.factory.annotation.Value("${GITHUB_TOKEN:}") String githubToken) {
        this.githubToken = githubToken.strip();
        this.jdbc = jdbc;
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.http = RestClient.builder().requestFactory(factory).build();
    }
    private Map<String,Object> preferences(Authentication auth) {
        var rows = jdbc.queryForList("SELECT github_username, leetcode_username, learning_focus FROM developer_preferences WHERE user_id=?", Long.parseLong(auth.getName()));
        return rows.isEmpty() ? Map.of() : rows.getFirst();
    }
    @GetMapping("/preferences")
    public ApiResponse<Map<String,Object>> preferencesEndpoint(Authentication auth) { return ApiResponse.success("Preferences", preferences(auth)); }
    @GetMapping("/github")
    public ApiResponse<Map<String,Object>> github(Authentication auth) { return observe(auth,"github",preferences(auth).get("github_username")); }
    @GetMapping("/leetcode")
    public ApiResponse<Map<String,Object>> leetcode(Authentication auth) { return observe(auth,"leetcode",preferences(auth).get("leetcode_username")); }
    private ApiResponse<Map<String,Object>> observe(Authentication auth,String platform,Object username) {
        var result=load(platform,username);
        var data=result.data();
        if ("ok".equals(data.get("status"))) {
            Object metric=platform.equals("github")?data.get("repositories"):((Map<?,?>)data.get("solved")).get("All");
            if(metric instanceof Number n) jdbc.update("INSERT INTO analytics_snapshots(user_id,platform,username,observed_date,metric) VALUES (?,?,?,?,?) ON DUPLICATE KEY UPDATE metric=VALUES(metric)",Long.parseLong(auth.getName()),platform,username,java.time.LocalDate.now(java.time.ZoneOffset.UTC),n.intValue());
        }
        return result;
    }
    @GetMapping("/history") public ApiResponse<List<Map<String,Object>>> history(Authentication auth) {
        return ApiResponse.success("History",jdbc.queryForList("SELECT platform,username,CAST(observed_date AS CHAR) AS observedDate,metric FROM analytics_snapshots WHERE user_id=? AND observed_date>=? ORDER BY observed_date,platform",Long.parseLong(auth.getName()),java.time.LocalDate.now(java.time.ZoneOffset.UTC).minusDays(89)));
    }
    private synchronized ApiResponse<Map<String,Object>> load(String platform, Object username) {
        if (!(username instanceof String name) || name.isBlank()) return ApiResponse.success("Not connected", Map.of("status","not_connected"));
        if (!name.matches("[A-Za-z0-9_-]{1,100}")) return ApiResponse.success("Invalid username", Map.of("status","unavailable"));
        String key = platform + ":" + name.toLowerCase(Locale.ROOT);
        long now = System.currentTimeMillis();
        Cached old = cache.get(key);
        if (old != null && old.expires() > now) return ApiResponse.success("Analytics", old.data());
        cache.entrySet().removeIf(e -> e.getValue().expires() <= now);
        Map<String,Object> data;
        try { data = platform.equals("github") ? githubData(name) : leetcodeData(name); }
        catch (org.springframework.web.client.RestClientResponseException ex) {
            int status = ex.getStatusCode().value();
            log.warn("Analytics upstream {} HTTP {}", platform, status);
            data = Map.of("status","unavailable", "username",name, "reason", status == 429 || status == 403 ? "rate_or_access_limit" : status == 401 ? "authentication" : status == 404 ? "not_found" : "upstream_error");
        } catch (RuntimeException ex) { log.warn("Analytics upstream {} failed: {}", platform, ex.getClass().getSimpleName()); data = Map.of("status","unavailable", "username",name); }
        if (cache.size() < 2000) cache.put(key,new Cached(now + ("ok".equals(data.get("status")) ? 300000 : 60000),data));
        return ApiResponse.success("Analytics",data);
    }
    private Map<String,Object> githubData(String name) {
        var profileRequest = http.get().uri("https://api.github.com/users/{name}",name).header("Accept","application/vnd.github+json").header("User-Agent","DEVTracker");
        if (!githubToken.isBlank()) profileRequest.header("Authorization", "Bearer " + githubToken);
        var profile = profileRequest.retrieve().body(new ParameterizedTypeReference<Map<String,Object>>(){});
        var reposRequest = http.get().uri("https://api.github.com/users/{name}/repos?per_page=100&sort=updated",name).header("Accept","application/vnd.github+json").header("User-Agent","DEVTracker");
        if (!githubToken.isBlank()) reposRequest.header("Authorization", "Bearer " + githubToken);
        var repos = reposRequest.retrieve().body(new ParameterizedTypeReference<List<Map<String,Object>>>(){});
        if (profile == null || repos == null) throw new IllegalStateException();
        Map<String,Integer> languages = new TreeMap<>();
        int stars=0;
        for (var repo:repos) { if(repo.get("language") instanceof String lang) languages.merge(lang,1,Integer::sum); if(repo.get("stargazers_count") instanceof Number n) stars+=n.intValue(); }
        return Map.of("status","ok","username",name,"repositories",profile.get("public_repos"),"followers",profile.get("followers"),"stars",stars,"languages",languages,"sampleSize",repos.size());
    }
    private Map<String,Object> leetcodeData(String name) {
        String query="query UserStats($username: String!) { matchedUser(username: $username) { username submitStatsGlobal { acSubmissionNum { difficulty count } } } }";
        var response=http.post().uri("https://leetcode.com/graphql").contentType(org.springframework.http.MediaType.APPLICATION_JSON).body(Map.of("query",query,"variables",Map.of("username",name))).retrieve().body(new ParameterizedTypeReference<Map<String,Object>>(){});
        if(response == null || !(response.get("data") instanceof Map<?,?> data) || !(data.get("matchedUser") instanceof Map<?,?> user) || !(user.get("submitStatsGlobal") instanceof Map<?,?> stats) || !(stats.get("acSubmissionNum") instanceof List<?> counts)) throw new IllegalStateException();
        Map<String,Integer> solved=new TreeMap<>();
        for(Object item:counts) if(item instanceof Map<?,?> row && row.get("difficulty") instanceof String difficulty && row.get("count") instanceof Number count) solved.put(difficulty,count.intValue());
        if(!solved.keySet().containsAll(List.of("All","Easy","Medium","Hard"))) throw new IllegalStateException();
        return Map.of("status","ok","username",name,"solved",solved);
    }
}
