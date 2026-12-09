package com.devtrack.backend.controller;

import com.devtrack.backend.dto.ApiResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.core.ParameterizedTypeReference;
import java.net.http.HttpClient;
import java.time.*;
import java.util.*;

@RestController
@RequestMapping("/api/analytics/github")
public class GithubContributionsController {
    private final JdbcTemplate jdbc;
    private final RestClient http;
    private final String token;
    private final tools.jackson.databind.ObjectMapper mapper;
    private record Entry(Instant fetched, Map<String,Object> data) {}
    private final Map<String,Entry> cache = new LinkedHashMap<>(16, .75f, true);
    private Instant retryAfter = Instant.EPOCH;
    private String failure = "unavailable";
    public GithubContributionsController(JdbcTemplate jdbc, tools.jackson.databind.ObjectMapper mapper, @Value("${GITHUB_TOKEN:}") String token) {
        this.jdbc=jdbc; this.mapper=mapper; this.token=token.strip();
        var factory=new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build());
        factory.setReadTimeout(Duration.ofSeconds(10));
        http=RestClient.builder().requestFactory(factory).build();
    }
    @GetMapping("/contributions")
    public ApiResponse<Map<String,Object>> contributions(Authentication auth, @RequestParam(defaultValue="90") int days) {
        if(!Set.of(30,90,365).contains(days)) throw new com.devtrack.backend.exception.BadRequestException("Unsupported date range");
        var rows=jdbc.queryForList("SELECT github_username FROM developer_preferences WHERE user_id=?",Long.parseLong(auth.getName()));
        if(rows.isEmpty() || !(rows.getFirst().get("github_username") instanceof String name) || name.isBlank()) return ApiResponse.success("Contributions",Map.of("status","not_connected"));
        if(!name.matches("[A-Za-z0-9-]{1,39}")) return ApiResponse.success("Contributions",Map.of("status","unavailable"));
        return ApiResponse.success("Contributions",load(name,days));
    }
    private static final String QUERY="""
        query($login:String!, $from:DateTime!, $to:DateTime!) {
          user(login:$login) { contributionsCollection(from:$from,to:$to) {
            commitContributionsByRepository(maxRepositories:100) { repository { nameWithOwner isPrivate licenseInfo { spdxId } } contributions { totalCount } }
            pullRequestContributionsByRepository(maxRepositories:100) { repository { nameWithOwner isPrivate licenseInfo { spdxId } } contributions { totalCount } }
            issueContributionsByRepository(maxRepositories:100) { repository { nameWithOwner isPrivate licenseInfo { spdxId } } contributions { totalCount } }
            pullRequestReviewContributionsByRepository(maxRepositories:100) { repository { nameWithOwner isPrivate licenseInfo { spdxId } } contributions { totalCount } }
          } }
          rateLimit { remaining resetAt }
        }
        """;
    private synchronized Map<String,Object> load(String name,int days) {
        Instant now=Instant.now(); String key=name.toLowerCase(Locale.ROOT)+":"+days;
        Entry old=cache.get(key);
        if(old==null){try{var rows=jdbc.query("SELECT fetched_at,payload FROM github_contribution_cache WHERE cache_key=? AND fetched_at>UTC_TIMESTAMP()-INTERVAL 24 HOUR",(rs,n)->new Entry(rs.getTimestamp(1).toInstant(),mapper.readValue(rs.getString(2),new tools.jackson.core.type.TypeReference<Map<String,Object>>(){})),key);if(!rows.isEmpty())old=rows.getFirst();}catch(RuntimeException ignored){}}
        if(old!=null && old.fetched().plusSeconds(900).isAfter(now)) return old.data();
        if(token.isBlank()) return fallback(old,"not_configured");
        if(retryAfter.isAfter(now)) return fallback(old,failure);
        try {
            var response=http.post().uri("https://api.github.com/graphql").header("Authorization","Bearer "+token).header("User-Agent","DEVTracker").contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .body(Map.of("query",QUERY,"variables",Map.of("login",name,"from",now.minus(Duration.ofDays(days)).toString(),"to",now.toString())))
                .retrieve().body(new ParameterizedTypeReference<Map<String,Object>>(){});
            if(response==null || response.containsKey("errors") || !(response.get("data") instanceof Map<?,?> data) || !(data.get("user") instanceof Map<?,?> user) || !(user.get("contributionsCollection") instanceof Map<?,?> collection)) {
                failure="unavailable"; retryAfter=now.plusSeconds(60); return fallback(old,failure);
            }
            Map<String,Map<String,Object>> repos=new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            String[] groups={"commitContributionsByRepository","pullRequestContributionsByRepository","issueContributionsByRepository","pullRequestReviewContributionsByRepository"};
            String[] fields={"commits","pullRequests","issues","reviews"};
            boolean capped=false;
            for(int i=0;i<groups.length;i++) {
                if(!(collection.get(groups[i]) instanceof List<?> list)) throw new IllegalStateException("Missing contribution group");
                if(list.size()>=100) capped=true;
                for(Object item:list) if(item instanceof Map<?,?> row && row.get("repository") instanceof Map<?,?> repo && Boolean.FALSE.equals(repo.get("isPrivate")) && repo.get("nameWithOwner") instanceof String full && full.matches("[A-Za-z0-9-]+/[A-Za-z0-9_.-]+") && !full.split("/",2)[0].equalsIgnoreCase(name) && row.get("contributions") instanceof Map<?,?> counts && counts.get("totalCount") instanceof Number count) {
                    var r=repos.computeIfAbsent(full,k->{Map<String,Object> m=new LinkedHashMap<>();m.put("name",k);m.put("commits",0);m.put("pullRequests",0);m.put("issues",0);m.put("reviews",0);m.put("license",repo.get("licenseInfo") instanceof Map<?,?> l && l.get("spdxId") instanceof String s?s:"");return m;});
                    r.put(fields[i],count.intValue());
                }
            }
            Map<String,Object> result=new LinkedHashMap<>(); result.put("status","ok");result.put("username",name);result.put("days",days);result.put("fetchedAt",now.toString());result.put("repositories",repos.values().stream().toList());result.put("capped",capped);
            if(data.get("rateLimit") instanceof Map<?,?> rate && rate.get("remaining") instanceof Number n && n.intValue()==0) {failure="rate_limited";retryAfter=rate.get("resetAt") instanceof String s?Instant.parse(s):now.plusSeconds(900);}
            try{jdbc.update("INSERT INTO github_contribution_cache(cache_key,fetched_at,payload) VALUES(?,?,?) ON DUPLICATE KEY UPDATE fetched_at=VALUES(fetched_at),payload=VALUES(payload)",key,java.sql.Timestamp.from(now),mapper.writeValueAsString(result));jdbc.update("DELETE FROM github_contribution_cache WHERE fetched_at<UTC_TIMESTAMP()-INTERVAL 24 HOUR");}catch(RuntimeException ignored){}
            cache.put(key,new Entry(now,result));while(cache.size()>200) cache.remove(cache.keySet().iterator().next());return result;
        } catch(RestClientResponseException ex) {
            int code=ex.getStatusCode().value();failure=code==401?"token_invalid":code==403||code==429?"rate_limited_or_forbidden":"unavailable";retryAfter=now.plusSeconds(code==401?900:code==403||code==429?300:60);return fallback(old,failure);
        } catch(RuntimeException ex) {failure="unavailable";retryAfter=now.plusSeconds(60);return fallback(old,failure);}
    }
    private Map<String,Object> fallback(Entry old,String reason) {
        if(old==null || old.fetched().plus(Duration.ofHours(24)).isBefore(Instant.now())) return Map.of("status",reason);
        var result=new LinkedHashMap<>(old.data());result.put("status","stale");result.put("reason",reason);return result;
    }
}
