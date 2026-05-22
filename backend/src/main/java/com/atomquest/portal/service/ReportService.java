package com.atomquest.portal.service;

import com.atomquest.portal.exception.ApiException;
import com.atomquest.portal.model.CheckIn;
import com.atomquest.portal.model.Cycle;
import com.atomquest.portal.model.Goal;
import com.atomquest.portal.model.User;
import com.atomquest.portal.model.enums.GoalStatus;
import com.atomquest.portal.model.enums.Quarter;
import com.atomquest.portal.model.enums.Role;
import com.atomquest.portal.repository.CheckInRepository;
import com.atomquest.portal.repository.CycleRepository;
import com.atomquest.portal.repository.GoalRepository;
import com.atomquest.portal.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportService {

    private final CycleRepository cycleRepository;
    private final GoalRepository goalRepository;
    private final UserRepository userRepository;
    private final CheckInRepository checkInRepository;

    public byte[] achievementReport(UUID cycleId, String department, String format) {
        Cycle cycle = cycleRepository.findById(cycleId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Cycle not found"));
        List<User> employees = userRepository.findByRole(Role.EMPLOYEE);
        if (department != null && !department.isBlank()) {
            employees = employees.stream()
                    .filter(u -> department.equalsIgnoreCase(u.getDepartment()))
                    .toList();
        }

        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{
                "Employee", "Department", "Manager", "Goal", "Thrust Area", "UoM",
                "Target", "Weightage", "Status", "Latest Quarter", "Latest Actual", "Weighted Score"
        });

        for (User employee : employees) {
            List<Goal> goals = goalRepository.findByEmployee_IdAndCycle_IdOrderByCreatedAtAsc(
                    employee.getId(), cycle.getId());
            String managerName = employee.getManager() != null ? employee.getManager().getFullName() : "";
            for (Goal goal : goals) {
                CheckIn latest = latestCheckin(goal.getId());
                String quarter = latest != null ? latest.getQuarter().getValue() : "";
                String actual = latest != null ? formatActual(latest) : "";
                double weighted = latest != null && latest.getComputedScore() != null
                        ? latest.getComputedScore() * goal.getWeightage() / 100.0
                        : 0.0;
                rows.add(new String[]{
                        employee.getFullName(),
                        employee.getDepartment() != null ? employee.getDepartment() : "",
                        managerName,
                        goal.getTitle(),
                        goal.getThrustArea(),
                        goal.getUomType().getValue(),
                        formatTarget(goal),
                        String.valueOf(goal.getWeightage()),
                        goal.getStatus().getValue(),
                        quarter,
                        actual,
                        String.format("%.2f", weighted)
                });
            }
        }

        if ("xlsx".equalsIgnoreCase(format)) {
            return toXlsx(rows);
        }
        return toCsv(rows);
    }

    public List<Map<String, Object>> completionDashboard(UUID cycleId) {
        Cycle cycle = cycleRepository.findById(cycleId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Cycle not found"));
        Quarter activeQuarter = CycleService.activeQuarter(cycle, LocalDate.now(ZoneOffset.UTC));
        List<User> managers = userRepository.findByRole(Role.MANAGER);
        List<Map<String, Object>> result = new ArrayList<>();

        for (User manager : managers) {
            List<User> team = userRepository.findByManager_Id(manager.getId());
            if (team.isEmpty()) {
                continue;
            }
            int teamSize = team.size();
            int totalGoals = 0;
            int submitted = 0;
            int locked = 0;
            int checkinsDone = 0;
            int checkinSlots = 0;

            for (User emp : team) {
                List<Goal> goals = goalRepository.findByEmployee_IdAndCycle_IdOrderByCreatedAtAsc(
                        emp.getId(), cycleId);
                totalGoals += goals.size();
                for (Goal g : goals) {
                    if (g.getStatus() == GoalStatus.SUBMITTED || g.getStatus() == GoalStatus.LOCKED) {
                        submitted++;
                    }
                    if (g.getStatus() == GoalStatus.LOCKED) {
                        locked++;
                        checkinSlots++;
                        if (checkInRepository.findByGoal_IdAndQuarter(g.getId(), activeQuarter).isPresent()) {
                            checkinsDone++;
                        }
                    }
                }
            }

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("manager_name", manager.getFullName());
            row.put("team_size", teamSize);
            row.put("goals_submitted_pct", pct(submitted, totalGoals));
            row.put("goals_approved_pct", pct(locked, totalGoals));
            row.put("checkins_done_pct", pct(checkinsDone, checkinSlots));
            row.put("active_quarter", activeQuarter.getValue());
            result.add(row);
        }
        return result;
    }

    public List<Map<String, Object>> employeeCheckinMatrix(UUID cycleId) {
        cycleRepository.findById(cycleId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Cycle not found"));
        List<User> employees = userRepository.findByRole(Role.EMPLOYEE);
        List<Map<String, Object>> matrix = new ArrayList<>();

        for (User employee : employees) {
            List<Goal> lockedGoals = goalRepository
                    .findByEmployee_IdAndCycle_IdAndStatusOrderByCreatedAtAsc(
                            employee.getId(), cycleId, GoalStatus.LOCKED);
            int goalCount = lockedGoals.size();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("employee_id", employee.getId());
            row.put("employee_name", employee.getFullName());
            row.put("department", employee.getDepartment());
            row.put("manager_name", employee.getManager() != null ? employee.getManager().getFullName() : null);
            row.put("total_locked_goals", goalCount);

            Map<String, Object> quarters = new LinkedHashMap<>();
            for (Quarter q : Quarter.values()) {
                int done = 0;
                int mgrReviewed = 0;
                for (Goal goal : lockedGoals) {
                    var opt = checkInRepository.findByGoal_IdAndQuarter(goal.getId(), q);
                    if (opt.isPresent()) {
                        done++;
                        if (opt.get().getManagerComment() != null && !opt.get().getManagerComment().isBlank()) {
                            mgrReviewed++;
                        }
                    }
                }
                Map<String, Object> qData = new LinkedHashMap<>();
                qData.put("checkins_done", done);
                qData.put("of_goals", goalCount);
                qData.put("employee_complete", goalCount > 0 && done == goalCount);
                qData.put("manager_reviewed", mgrReviewed);
                qData.put("manager_complete", goalCount > 0 && mgrReviewed == goalCount);
                quarters.put(q.getValue(), qData);
            }
            row.put("quarters", quarters);
            matrix.add(row);
        }
        return matrix;
    }

    private CheckIn latestCheckin(UUID goalId) {
        List<CheckIn> checkins = checkInRepository.findByGoal_IdOrderByQuarterAsc(goalId);
        return checkins.isEmpty() ? null : checkins.get(checkins.size() - 1);
    }

    private static String formatTarget(Goal goal) {
        if (goal.getUomType().getValue().equals("timeline")) {
            return goal.getTargetDate() != null ? goal.getTargetDate().toString() : "";
        }
        return goal.getTargetValue() != null ? String.valueOf(goal.getTargetValue()) : "";
    }

    private static String formatActual(CheckIn checkIn) {
        if (checkIn.getCompletionDate() != null) {
            return checkIn.getCompletionDate().toString();
        }
        return checkIn.getActualValue() != null ? String.valueOf(checkIn.getActualValue()) : "";
    }

    private static int pct(int part, int total) {
        if (total == 0) {
            return 0;
        }
        return (int) Math.round(100.0 * part / total);
    }

    private static byte[] toCsv(List<String[]> rows) {
        StringBuilder sb = new StringBuilder();
        for (String[] row : rows) {
            for (int i = 0; i < row.length; i++) {
                if (i > 0) {
                    sb.append(',');
                }
                sb.append('"').append(row[i].replace("\"", "\"\"")).append('"');
            }
            sb.append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] toXlsx(List<String[]> rows) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Achievement");
            for (int r = 0; r < rows.size(); r++) {
                Row row = sheet.createRow(r);
                String[] data = rows.get(r);
                for (int c = 0; c < data.length; c++) {
                    row.createCell(c).setCellValue(data[c]);
                }
            }
            workbook.write(out);
            return out.toByteArray();
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to generate Excel report");
        }
    }
}
