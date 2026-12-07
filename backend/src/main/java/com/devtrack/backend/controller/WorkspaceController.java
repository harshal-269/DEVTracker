package com.devtrack.backend.controller;
import com.devtrack.backend.dto.ApiResponse;
import com.devtrack.backend.exception.ResourceNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController
@RequestMapping("/api/workspace")
public class WorkspaceController {
 private final JdbcTemplate jdbc;
 public WorkspaceController(JdbcTemplate jdbc){this.jdbc=jdbc;}
 private long uid(Authentication a){return Long.parseLong(a.getName());}
 public record Topic(@NotBlank @Pattern(regexp="arrays|strings|hashing|sorting|binary-search|linked-lists|stacks|queues|trees|graphs|recursion|backtracking|greedy|dp|heaps|tries") String topic, boolean completed){}
 public record Name(@NotBlank @Size(max=120) String name){}
 public record Task(@NotBlank @Size(max=160) String title){}
 public record Completion(boolean completed){}
 @GetMapping public ApiResponse<Map<String,Object>> get(Authentication a){long u=uid(a);return ApiResponse.success("Workspace loaded",Map.of("topics",jdbc.queryForList("SELECT topic FROM dsa_progress WHERE user_id=?",String.class,u),"projects",jdbc.queryForList("SELECT id,name FROM developer_projects WHERE user_id=? ORDER BY id DESC",u),"tasks",jdbc.queryForList("SELECT t.id,t.project_id AS projectId,t.title,t.completed FROM project_tasks t JOIN developer_projects p ON p.id=t.project_id WHERE p.user_id=? ORDER BY t.id",u)));}
 @PutMapping("/topics") public ApiResponse<Void> topic(Authentication a,@Valid @RequestBody Topic r){if(r.completed())jdbc.update("INSERT INTO dsa_progress(user_id,topic) VALUES (?,?) ON DUPLICATE KEY UPDATE topic=VALUES(topic)",uid(a),r.topic());else jdbc.update("DELETE FROM dsa_progress WHERE user_id=? AND topic=?",uid(a),r.topic());return ApiResponse.success("Progress saved",null);}
 @PostMapping("/projects") public ApiResponse<Void> project(Authentication a,@Valid @RequestBody Name r){jdbc.update("INSERT INTO developer_projects(user_id,name) VALUES (?,?)",uid(a),r.name().strip());return ApiResponse.success("Project created",null);}
 @DeleteMapping("/projects/{id}") public ApiResponse<Void> deleteProject(Authentication a,@PathVariable long id){if(jdbc.update("DELETE FROM developer_projects WHERE id=? AND user_id=?",id,uid(a))==0)throw new ResourceNotFoundException("Project not found");return ApiResponse.success("Project removed",null);}
 @PostMapping("/projects/{id}/tasks") public ApiResponse<Void> task(Authentication a,@PathVariable long id,@Valid @RequestBody Task r){if(jdbc.update("INSERT INTO project_tasks(project_id,title) SELECT id,? FROM developer_projects WHERE id=? AND user_id=?",r.title().strip(),id,uid(a))==0)throw new ResourceNotFoundException("Project not found");return ApiResponse.success("Task created",null);}
 @PutMapping("/tasks/{id}") public ApiResponse<Void> complete(Authentication a,@PathVariable long id,@RequestBody Completion r){jdbc.update("UPDATE project_tasks SET completed=? WHERE id=? AND project_id IN (SELECT id FROM developer_projects WHERE user_id=?)",r.completed(),id,uid(a));return ApiResponse.success("Task updated",null);}
 @DeleteMapping("/tasks/{id}") public ApiResponse<Void> deleteTask(Authentication a,@PathVariable long id){if(jdbc.update("DELETE FROM project_tasks WHERE id=? AND project_id IN (SELECT id FROM developer_projects WHERE user_id=?)",id,uid(a))==0)throw new ResourceNotFoundException("Task not found");return ApiResponse.success("Task removed",null);}
}
