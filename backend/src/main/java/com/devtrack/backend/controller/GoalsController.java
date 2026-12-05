package com.devtrack.backend.controller;
import com.devtrack.backend.dto.ApiResponse;
import com.devtrack.backend.exception.BadRequestException;
import com.devtrack.backend.exception.ResourceNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.*;
@RestController
@RequestMapping("/api/goals")
public class GoalsController {
 private final JdbcTemplate jdbc;
 public GoalsController(JdbcTemplate jdbc){this.jdbc=jdbc;}
 private long uid(Authentication a){return Long.parseLong(a.getName());}
 public record Create(@NotBlank @Size(max=120) String title,@Min(1) @Max(1000000) int target,LocalDate dueDate){}
 public record Update(@Min(0) @Max(1000000) int progress){}
 @GetMapping public ApiResponse<List<Map<String,Object>>> list(Authentication a){return ApiResponse.success("Goals",jdbc.queryForList("SELECT id,title,target,progress,due_date AS dueDate FROM developer_goals WHERE user_id=? ORDER BY id DESC",uid(a)));}
 @PostMapping public ApiResponse<Void> create(Authentication a,@Valid @RequestBody Create r){jdbc.update("INSERT INTO developer_goals(user_id,title,target,due_date) VALUES (?,?,?,?)",uid(a),r.title().strip(),r.target(),r.dueDate());return ApiResponse.success("Goal created",null);}
 @PutMapping("/{id}") public ApiResponse<Void> update(Authentication a,@PathVariable long id,@Valid @RequestBody Update r){var rows=jdbc.queryForList("SELECT target FROM developer_goals WHERE id=? AND user_id=?",Integer.class,id,uid(a));if(rows.isEmpty())throw new ResourceNotFoundException("Goal not found");if(r.progress()>rows.getFirst())throw new BadRequestException("Progress exceeds target");jdbc.update("UPDATE developer_goals SET progress=? WHERE id=? AND user_id=?",r.progress(),id,uid(a));return ApiResponse.success("Goal updated",null);}
 @DeleteMapping("/{id}") public ApiResponse<Void> delete(Authentication a,@PathVariable long id){if(jdbc.update("DELETE FROM developer_goals WHERE id=? AND user_id=?",id,uid(a))==0)throw new ResourceNotFoundException("Goal not found");return ApiResponse.success("Goal deleted",null);}
}
