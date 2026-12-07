package com.devtrack.backend.controller;
import com.devtrack.backend.dto.ApiResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.core.ParameterizedTypeReference;
import tools.jackson.databind.ObjectMapper;
import java.net.http.HttpClient;
import java.time.*;
import java.util.*;
@RestController
@RequestMapping("/api/analytics/leetcode")
public class LeetcodeActivityController {
    private final JdbcTemplate jdbc;
    private final RestClient http;
    private final ObjectMapper mapper;
    private record Cached(Instant expires,Map<String,Object> data) {}
    private final Map<String,Cached> cache=new HashMap<>();
    public LeetcodeActivityController(JdbcTemplate jdbc,ObjectMapper mapper){this.jdbc=jdbc;this.mapper=mapper;var factory=new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build());factory.setReadTimeout(Duration.ofSeconds(8));http=RestClient.builder().requestFactory(factory).build();}
    @GetMapping("/activity") public ApiResponse<Map<String,Object>> activity(Authentication auth){
        long id=Long.parseLong(auth.getName());var rows=jdbc.queryForList("SELECT leetcode_username FROM developer_preferences WHERE user_id=?",id);
        if(rows.isEmpty() || !(rows.getFirst().get("leetcode_username") instanceof String name) || name.isBlank())return ApiResponse.success("Activity",Map.of("status","not_connected"));
        if(!name.matches("[A-Za-z0-9_-]{1,100}"))return ApiResponse.success("Activity",Map.of("status","unavailable"));
        var result=load(name);if("ok".equals(result.get("status")))ActivityHistory.save(jdbc,id,"leetcode",name,result.get("days"));return ApiResponse.success("Activity",result);
    }
    private synchronized Map<String,Object> load(String name){
        var now=Instant.now();var key=name.toLowerCase(Locale.ROOT);var old=cache.get(key);if(old!=null&&old.expires().isAfter(now))return old.data();
        Map<String,Object> result;
        try {
            String query="query($username:String!){matchedUser(username:$username){userCalendar{submissionCalendar activeYears streak totalActiveDays}} recentAcSubmissionList(username:$username,limit:15){title titleSlug timestamp}}";
            var response=http.post().uri("https://leetcode.com/graphql").contentType(org.springframework.http.MediaType.APPLICATION_JSON).body(Map.of("query",query,"variables",Map.of("username",name))).retrieve().body(new ParameterizedTypeReference<Map<String,Object>>(){});
            if(response==null||response.containsKey("errors")||!(response.get("data") instanceof Map<?,?> data)||!(data.get("matchedUser") instanceof Map<?,?> user)||!(user.get("userCalendar") instanceof Map<?,?> calendar)||!(calendar.get("submissionCalendar") instanceof String raw))throw new IllegalStateException();
            Map<String,Integer> counts=new TreeMap<>();var node=mapper.readValue(raw,Map.class);
            for(Object k:node.keySet()){var date=Instant.ofEpochSecond(Long.parseLong(k.toString())).atZone(ZoneOffset.UTC).toLocalDate();if(node.get(k) instanceof Number n && n.intValue()>=0)counts.merge(date.toString(),n.intValue(),Integer::sum);}
            List<Map<String,Object>> days=new ArrayList<>();counts.forEach((date,count)->days.add(Map.of("date",date,"count",count)));
            result=new LinkedHashMap<>();result.put("status","ok");result.put("days",days);result.put("username",name);result.put("fetchedAt",now.toString());if(data.get("recentAcSubmissionList") instanceof List<?> list)result.put("recent",list);
        }catch(Exception ex){result=Map.of("status","unavailable");}
        cache.entrySet().removeIf(e->!e.getValue().expires().isAfter(now));if(cache.size()<500)cache.put(key,new Cached(now.plusSeconds("ok".equals(result.get("status"))?900:60),result));return result;
    }
    @GetMapping("/history") public ApiResponse<List<Map<String,Object>>> history(Authentication auth){return ApiResponse.success("Activity history",jdbc.queryForList("SELECT platform,username,CAST(activity_date AS CHAR) AS date,activity_count AS count FROM activity_days WHERE user_id=? ORDER BY activity_date",Long.parseLong(auth.getName())));}
}
