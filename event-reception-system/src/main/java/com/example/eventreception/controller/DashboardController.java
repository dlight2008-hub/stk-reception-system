package com.example.eventreception.controller;

import com.example.eventreception.domain.entity.Room;
import com.example.eventreception.domain.enums.EventStatus;
import com.example.eventreception.domain.enums.Gender;
import com.example.eventreception.domain.enums.MaterialTargetType;
import com.example.eventreception.domain.enums.ParticipantCategory;
import com.example.eventreception.domain.enums.RoomGenderPolicy;
import com.example.eventreception.service.AllocationService;
import com.example.eventreception.service.DashboardService;
import com.example.eventreception.service.EventService;
import com.example.eventreception.service.MaterialService;
import com.example.eventreception.service.ParticipantService;
import com.example.eventreception.service.RoomService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class DashboardController {
    private static final Logger log = LoggerFactory.getLogger(DashboardController.class);

    private final DashboardService dashboardService;
    private final EventService eventService;
    private final ParticipantService participantService;
    private final RoomService roomService;
    private final AllocationService allocationService;
    private final MaterialService materialService;

    public DashboardController(DashboardService dashboardService,
                               EventService eventService,
                               ParticipantService participantService,
                               RoomService roomService,
                               AllocationService allocationService,
                               MaterialService materialService) {
        this.dashboardService = dashboardService;
        this.eventService = eventService;
        this.participantService = participantService;
        this.roomService = roomService;
        this.allocationService = allocationService;
        this.materialService = materialService;
    }

    @GetMapping({"/", "/dashboard"})
    public String dashboard(Model model) {
        long start = System.currentTimeMillis();
        model.addAttribute("view", dashboardService.loadDashboard());
        log.info("dashboard controller total={}ms", System.currentTimeMillis() - start);
        return "dashboard/index";
    }

    @GetMapping("/events")
    public String events(Model model) {
        model.addAttribute("events", eventService.findAll());
        model.addAttribute("statuses", EventStatus.values());
        return "events/index";
    }

    @PostMapping("/events")
    public String createEvent(@RequestParam String code,
                              @RequestParam String name,
                              @RequestParam EventStatus status,
                              @RequestParam String startDate,
                              @RequestParam String endDate,
                              @RequestParam(required = false) String province,
                              @RequestParam(required = false) String city,
                              @RequestParam(required = false) String county,
                              @RequestParam(required = false) String description,
                              RedirectAttributes redirectAttributes) {
        try {
            eventService.create(new EventService.EventForm(code, name, status,
                    java.time.LocalDate.parse(startDate), java.time.LocalDate.parse(endDate),
                    province, city, county, description));
            redirectAttributes.addFlashAttribute("success", "活动已创建");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/events";
    }

    @PostMapping("/events/{id}/update")
    public String updateEvent(@PathVariable Long id,
                              @RequestParam String code,
                              @RequestParam String name,
                              @RequestParam EventStatus status,
                              @RequestParam String startDate,
                              @RequestParam String endDate,
                              @RequestParam(required = false) String province,
                              @RequestParam(required = false) String city,
                              @RequestParam(required = false) String county,
                              @RequestParam(required = false) String description,
                              RedirectAttributes redirectAttributes) {
        try {
            eventService.update(id, new EventService.EventForm(code, name, status,
                    java.time.LocalDate.parse(startDate), java.time.LocalDate.parse(endDate),
                    province, city, county, description));
            redirectAttributes.addFlashAttribute("success", "活动已更新");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/events";
    }

    @PostMapping("/events/{id}/delete")
    public String deleteEvent(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            eventService.delete(id);
            redirectAttributes.addFlashAttribute("success", "活动已删除");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/events";
    }

    @GetMapping("/participants")
    public String participants(Model model) {
        model.addAttribute("participants", participantService.findAll());
        model.addAttribute("events", eventService.findAll());
        model.addAttribute("genders", Gender.values());
        model.addAttribute("categories", ParticipantCategory.values());
        return "participants/index";
    }

    @PostMapping("/participants")
    public String createParticipant(@RequestParam Long eventId,
                                    @RequestParam String name,
                                    @RequestParam Gender gender,
                                    @RequestParam ParticipantCategory category,
                                    @RequestParam String attendStartDate,
                                    @RequestParam String attendEndDate,
                                    @RequestParam(required = false) String phone,
                                    @RequestParam(required = false) String identityCard,
                                    @RequestParam(required = false) String notes,
                                    RedirectAttributes redirectAttributes) {
        try {
            participantService.create(new ParticipantService.ParticipantForm(eventId, name, gender, category,
                    java.time.LocalDate.parse(attendStartDate), java.time.LocalDate.parse(attendEndDate), phone,
                    identityCard, notes));
            redirectAttributes.addFlashAttribute("success", "人员已创建");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/participants";
    }

    @PostMapping("/participants/{id}/update")
    public String updateParticipant(@PathVariable Long id,
                                    @RequestParam Long eventId,
                                    @RequestParam String name,
                                    @RequestParam Gender gender,
                                    @RequestParam ParticipantCategory category,
                                    @RequestParam String attendStartDate,
                                    @RequestParam String attendEndDate,
                                    @RequestParam(required = false) String phone,
                                    @RequestParam(required = false) String identityCard,
                                    @RequestParam(required = false) String notes,
                                    RedirectAttributes redirectAttributes) {
        try {
            participantService.update(id, new ParticipantService.ParticipantForm(eventId, name, gender, category,
                    java.time.LocalDate.parse(attendStartDate), java.time.LocalDate.parse(attendEndDate), phone,
                    identityCard, notes));
            redirectAttributes.addFlashAttribute("success", "人员已更新");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/participants";
    }

    @PostMapping("/participants/{id}/delete")
    public String deleteParticipant(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            participantService.delete(id);
            redirectAttributes.addFlashAttribute("success", "人员已删除");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/participants";
    }

    @GetMapping("/rooms")
    public String rooms(Model model) {
        model.addAttribute("rooms", roomService.findAll());
        model.addAttribute("events", eventService.findAll());
        model.addAttribute("categories", ParticipantCategory.values());
        model.addAttribute("policies", RoomGenderPolicy.values());
        model.addAttribute("bedMap", roomService.findAll().stream()
                .collect(java.util.stream.Collectors.toMap(Room::getId, room -> roomService.findBeds(room.getId()))));
        return "rooms/index";
    }

    @PostMapping("/rooms")
    public String createRoom(@RequestParam Long eventId,
                             @RequestParam String roomNo,
                             @RequestParam String roomName,
                             @RequestParam Integer capacity,
                             @RequestParam ParticipantCategory category,
                             @RequestParam RoomGenderPolicy genderPolicy,
                             RedirectAttributes redirectAttributes) {
        try {
            roomService.create(new RoomService.RoomForm(eventId, roomNo, roomName, capacity, category, genderPolicy));
            redirectAttributes.addFlashAttribute("success", "房间已创建并初始化床位");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/rooms";
    }

    @PostMapping("/rooms/{id}/update")
    public String updateRoom(@PathVariable Long id,
                             @RequestParam Long eventId,
                             @RequestParam String roomNo,
                             @RequestParam String roomName,
                             @RequestParam Integer capacity,
                             @RequestParam ParticipantCategory category,
                             @RequestParam RoomGenderPolicy genderPolicy,
                             RedirectAttributes redirectAttributes) {
        try {
            roomService.update(id, new RoomService.RoomForm(eventId, roomNo, roomName, capacity, category, genderPolicy));
            redirectAttributes.addFlashAttribute("success", "房间已更新");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/rooms";
    }

    @PostMapping("/rooms/{id}/reinit-beds")
    public String reinitBeds(@PathVariable Long id,
                             @RequestParam Integer capacity,
                             RedirectAttributes redirectAttributes) {
        try {
            roomService.reinitBeds(id, capacity);
            redirectAttributes.addFlashAttribute("success", "床位已重新初始化");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/rooms";
    }

    @PostMapping("/rooms/{id}/delete")
    public String deleteRoom(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            roomService.delete(id);
            redirectAttributes.addFlashAttribute("success", "房间已删除");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/rooms";
    }

    @GetMapping("/allocations")
    public String allocations(Model model) {
        model.addAttribute("view", allocationService.loadPage());
        return "allocations/index";
    }

    @PostMapping("/allocations")
    public String createAllocation(@RequestParam Long participantId,
                                   @RequestParam Long bedId,
                                   RedirectAttributes redirectAttributes) {
        try {
            allocationService.assign(participantId, bedId);
            redirectAttributes.addFlashAttribute("success", "住宿分配已创建，可在下方“当前分配记录”中复核结果");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/allocations";
    }

    @PostMapping("/allocations/auto")
    public String autoAllocate(RedirectAttributes redirectAttributes) {
        try {
            AllocationService.AutoAssignResult result = allocationService.autoAssign();
            if (result.successCount() == 0 && !result.failures().isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "自动分配未成功：本次 0 / " + result.totalCount() + "，未分配原因：" + result.failures().stream()
                        .map(failure -> failure.participantName() + "（" + failure.reason() + "）")
                        .reduce((left, right) -> left + "；" + right)
                        .orElse("没有可分配床位"));
            } else {
                String failureSummary = result.failures().isEmpty() ? "" : "；仍需人工处理：" + result.failures().stream()
                        .map(failure -> failure.participantName() + "（" + failure.reason() + "）")
                        .reduce((left, right) -> left + "；" + right)
                        .orElse("");
                redirectAttributes.addFlashAttribute("success", "自动分配完成：成功 " + result.successCount() + " / " + result.totalCount() + failureSummary);
            }
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/allocations";
    }

    @PostMapping("/allocations/{id}/cancel")
    public String cancelAllocation(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            allocationService.cancel(id);
            redirectAttributes.addFlashAttribute("success", "住宿分配已取消");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/allocations";
    }

    @GetMapping("/materials")
    public String materials(Model model) {
        model.addAttribute("view", materialService.loadPage());
        return "materials/index";
    }

    @PostMapping("/materials")
    public String createMaterial(@RequestParam Long eventId,
                                 @RequestParam MaterialTargetType targetType,
                                 @RequestParam String targetCode,
                                 @RequestParam String materialName,
                                 @RequestParam java.math.BigDecimal unitQty,
                                 @RequestParam String unit,
                                 RedirectAttributes redirectAttributes) {
        try {
            materialService.create(new MaterialService.MaterialDefinitionForm(eventId, targetType, targetCode, materialName, unitQty, unit));
            redirectAttributes.addFlashAttribute("success", "物资模板已创建");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/materials";
    }

    @PostMapping("/materials/{id}/update")
    public String updateMaterial(@PathVariable Long id,
                                 @RequestParam Long eventId,
                                 @RequestParam MaterialTargetType targetType,
                                 @RequestParam String targetCode,
                                 @RequestParam String materialName,
                                 @RequestParam java.math.BigDecimal unitQty,
                                 @RequestParam String unit,
                                 RedirectAttributes redirectAttributes) {
        try {
            materialService.update(id, new MaterialService.MaterialDefinitionForm(eventId, targetType, targetCode, materialName, unitQty, unit));
            redirectAttributes.addFlashAttribute("success", "物资模板已更新");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/materials";
    }

    @PostMapping("/materials/{id}/delete")
    public String deleteMaterial(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            materialService.delete(id);
            redirectAttributes.addFlashAttribute("success", "物资模板已删除");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/materials";
    }
}
