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
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AnalyticsService {

    private final CycleRepository cycleRepository;
    private final GoalRepository goalRepository;
    private final UserRepository userRepository;
    private final CheckInRepository checkInRepository;

    public Map<String, Object> qoqTrends() {
        List<String> quarters = List.of("Q1", "Q2", "Q3", "Q4");
        List<Double> weightedScores = new ArrayList<>();
        for (Quarter q : Quarter.values()) {
            double sum = 0;
            int count = 0;
            List<CheckIn> all = checkInRepository.findAll();
            for (CheckIn ci : all) {
                if (ci.getQuarter() == q && ci.getComputedScore() != null) {
                    sum += ci.getComputedScore() * ci.getGoal().getWeightage() / 100.0;
                    count++;
                }
            }
            weightedScores.add(count > 0 ? Math.round(sum / count * 100.0) / 100.0 : 0.0);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("quarters", quarters);
        result.put("weighted_scores", weightedScores);
        return result;
    }

    public Map<String, Object> goalDistribution(UUID cycleId) {
        cycleRepository.findById(cycleId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Cycle not found"));
        List<Goal> goals = goalRepository.findByCycle_Id(cycleId);
        Map<String, Integer> thrust = new LinkedHashMap<>();
        Map<String, Integer> uom = new LinkedHashMap<>();
        Map<String, Integer> status = new LinkedHashMap<>();
        for (Goal g : goals) {
            thrust.merge(g.getThrustArea(), 1, Integer::sum);
            uom.merge(g.getUomType().getValue(), 1, Integer::sum);
            status.merge(g.getStatus().getValue(), 1, Integer::sum);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("thrust_area", thrust);
        result.put("uom_type", uom);
        result.put("status", status);
        return result;
    }

    public Map<String, Object> completionHeatmap(UUID cycleId) {
        Cycle cycle = cycleRepository.findById(cycleId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Cycle not found"));
        List<String> quarters = List.of("Q1", "Q2", "Q3", "Q4");
        List<User> employees = userRepository.findByRole(Role.EMPLOYEE);
        Map<String, List<User>> byDept = new LinkedHashMap<>();
        for (User e : employees) {
            String dept = e.getDepartment() != null ? e.getDepartment() : "Unassigned";
            byDept.computeIfAbsent(dept, k -> new ArrayList<>()).add(e);
        }

        List<Map<String, Object>> rows = new ArrayList<>();
        for (var entry : byDept.entrySet()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("department", entry.getKey());
            for (Quarter q : Quarter.values()) {
                int slots = 0;
                int done = 0;
                for (User emp : entry.getValue()) {
                    List<Goal> locked = goalRepository.findByEmployee_IdAndCycle_IdAndStatusOrderByCreatedAtAsc(
                            emp.getId(), cycle.getId(), GoalStatus.LOCKED);
                    slots += locked.size();
                    for (Goal g : locked) {
                        if (checkInRepository.findByGoal_IdAndQuarter(g.getId(), q).isPresent()) {
                            done++;
                        }
                    }
                }
                row.put(q.getValue(), slots > 0 ? (int) Math.round(100.0 * done / slots) : 0);
            }
            rows.add(row);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("departments", byDept.keySet().stream().sorted().toList());
        result.put("quarters", quarters);
        result.put("rows", rows);
        return result;
    }

    public Map<String, Object> managerEffectiveness(UUID cycleId) {
        cycleRepository.findById(cycleId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Cycle not found"));
        List<String> quarters = List.of("Q1", "Q2", "Q3", "Q4");
        List<User> managers = userRepository.findByRole(Role.MANAGER);
        List<Map<String, Object>> managerRows = new ArrayList<>();

        for (User manager : managers) {
            List<User> team = userRepository.findByManager_Id(manager.getId());
            int goalsTotal = 0;
            int goalsLocked = 0;
            int submitted = 0;
            Map<String, Integer> checkinPctByQ = new LinkedHashMap<>();
            int overallDone = 0;
            int overallSlots = 0;

            for (Quarter q : Quarter.values()) {
                int done = 0;
                int slots = 0;
                for (User emp : team) {
                    List<Goal> goals = goalRepository.findByEmployee_IdAndCycle_IdOrderByCreatedAtAsc(
                            emp.getId(), cycleId);
                    goalsTotal += goals.size();
                    for (Goal g : goals) {
                        if (g.getStatus() == GoalStatus.SUBMITTED || g.getStatus() == GoalStatus.LOCKED) {
                            submitted++;
                        }
                        if (g.getStatus() == GoalStatus.LOCKED) {
                            goalsLocked++;
                            slots++;
                            overallSlots++;
                            if (checkInRepository.findByGoal_IdAndQuarter(g.getId(), q).isPresent()) {
                                done++;
                                overallDone++;
                            }
                        }
                    }
                }
                checkinPctByQ.put(q.getValue(), slots > 0 ? (int) Math.round(100.0 * done / slots) : 0);
            }

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("manager_id", manager.getId());
            row.put("manager_name", manager.getFullName());
            row.put("department", manager.getDepartment());
            row.put("team_size", team.size());
            row.put("goals_total", goalsTotal);
            row.put("goals_locked", goalsLocked);
            row.put("approval_rate_pct", goalsTotal > 0 ? (int) Math.round(100.0 * goalsLocked / goalsTotal) : 0);
            row.put("checkin_pct_by_quarter", checkinPctByQ);
            row.put("checkin_pct_overall", overallSlots > 0 ? (int) Math.round(100.0 * overallDone / overallSlots) : 0);
            managerRows.add(row);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("quarters", quarters);
        result.put("managers", managerRows);
        return result;
    }
}
