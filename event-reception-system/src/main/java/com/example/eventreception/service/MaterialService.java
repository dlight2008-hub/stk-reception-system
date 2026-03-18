package com.example.eventreception.service;

import com.example.eventreception.domain.entity.EventActivity;
import com.example.eventreception.domain.entity.MaterialDefinition;
import com.example.eventreception.domain.entity.MaterialStatSnapshot;
import com.example.eventreception.domain.entity.Participant;
import com.example.eventreception.domain.entity.Room;
import com.example.eventreception.domain.enums.MaterialTargetType;
import com.example.eventreception.domain.enums.ParticipantCategory;
import com.example.eventreception.repository.EventActivityRepository;
import com.example.eventreception.repository.MaterialDefinitionRepository;
import com.example.eventreception.repository.MaterialStatSnapshotRepository;
import com.example.eventreception.repository.ParticipantRepository;
import com.example.eventreception.repository.RoomRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class MaterialService {
    private static final Logger log = LoggerFactory.getLogger(MaterialService.class);

    public static final MaterialTargetType TARGET_TYPE_PARTICIPANT = MaterialTargetType.PARTICIPANT_CATEGORY;
    public static final MaterialTargetType TARGET_TYPE_ROOM = MaterialTargetType.ROOM_CATEGORY;
    public static final String SCOPE_PARTICIPANT = "PARTICIPANT";
    public static final String SCOPE_ROOM = "ROOM";
    public static final String SCOPE_TOTAL = "TOTAL";

    private final MaterialDefinitionRepository materialDefinitionRepository;
    private final MaterialStatSnapshotRepository materialStatSnapshotRepository;
    private final EventActivityRepository eventActivityRepository;
    private final ParticipantRepository participantRepository;
    private final RoomRepository roomRepository;

    public MaterialService(MaterialDefinitionRepository materialDefinitionRepository,
                           MaterialStatSnapshotRepository materialStatSnapshotRepository,
                           EventActivityRepository eventActivityRepository,
                           ParticipantRepository participantRepository,
                           RoomRepository roomRepository) {
        this.materialDefinitionRepository = materialDefinitionRepository;
        this.materialStatSnapshotRepository = materialStatSnapshotRepository;
        this.eventActivityRepository = eventActivityRepository;
        this.participantRepository = participantRepository;
        this.roomRepository = roomRepository;
    }

    @Transactional
    public void create(MaterialDefinitionForm form) {
        EventActivity event = eventActivityRepository.findById(form.eventId())
                .orElseThrow(() -> new IllegalArgumentException("活动不存在"));
        MaterialDefinition definition = new MaterialDefinition();
        definition.setEvent(event);
        definition.setTargetType(form.targetType());
        definition.setTargetCode(normalizeTargetCode(form.targetType(), form.targetCode()));
        definition.setMaterialName(requireText(form.materialName(), "物资名称不能为空"));
        definition.setUnitQty(normalizeQty(form.unitQty()));
        definition.setUnit(requireText(form.unit(), "单位不能为空"));
        materialDefinitionRepository.save(definition);
        refreshSnapshots(event.getId());
    }

    @Transactional
    public void update(Long id, MaterialDefinitionForm form) {
        MaterialDefinition definition = materialDefinitionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("物资定义不存在"));
        EventActivity oldEvent = definition.getEvent();
        EventActivity event = eventActivityRepository.findById(form.eventId())
                .orElseThrow(() -> new IllegalArgumentException("活动不存在"));
        definition.setEvent(event);
        definition.setTargetType(form.targetType());
        definition.setTargetCode(normalizeTargetCode(form.targetType(), form.targetCode()));
        definition.setMaterialName(requireText(form.materialName(), "物资名称不能为空"));
        definition.setUnitQty(normalizeQty(form.unitQty()));
        definition.setUnit(requireText(form.unit(), "单位不能为空"));
        materialDefinitionRepository.save(definition);
        if (!oldEvent.getId().equals(event.getId())) {
            refreshSnapshots(oldEvent.getId());
        }
        refreshSnapshots(event.getId());
    }

    @Transactional
    public void delete(Long id) {
        MaterialDefinition definition = materialDefinitionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("物资定义不存在"));
        Long eventId = definition.getEvent().getId();
        materialDefinitionRepository.delete(definition);
        refreshSnapshots(eventId);
    }

    public MaterialPageView loadPage() {
        List<EventActivity> events = eventActivityRepository.findAll().stream()
                .sorted(Comparator.comparing(EventActivity::getStartDate).thenComparing(EventActivity::getId))
                .toList();
        List<MaterialDefinition> definitions = materialDefinitionRepository.findAllByOrderByEventIdAscTargetTypeAscTargetCodeAscMaterialNameAsc();
        List<EventMaterialView> eventViews = events.stream()
                .map(this::buildEventMaterialView)
                .toList();
        List<EventMaterialView> activeEventViews = eventViews.stream()
                .filter(view -> view.definitionCount() > 0)
                .toList();
        List<EventActivity> eventsWithoutDefinitions = eventViews.stream()
                .filter(view -> view.definitionCount() == 0)
                .map(EventMaterialView::event)
                .toList();
        long linkedDashboardCount = loadSummariesForDashboard().size();
        return new MaterialPageView(events, ParticipantCategory.values(), MaterialTargetType.values(), definitions, eventViews,
                activeEventViews, eventsWithoutDefinitions, activeEventViews.size(), linkedDashboardCount);
    }

    public List<EventMaterialSummary> loadSummariesForDashboard() {
        long start = System.currentTimeMillis();
        List<EventActivity> events = eventActivityRepository.findAll().stream()
                .sorted(Comparator.comparing(EventActivity::getStartDate).thenComparing(EventActivity::getId))
                .toList();

        Map<Long, Integer> definitionCountByEvent = materialDefinitionRepository
                .findAllByOrderByEventIdAscTargetTypeAscTargetCodeAscMaterialNameAsc().stream()
                .collect(Collectors.groupingBy(definition -> definition.getEvent().getId(), LinkedHashMap::new, Collectors.collectingAndThen(Collectors.counting(), Long::intValue)));

        Map<Long, Integer> participantCountByEvent = participantRepository.findAllByOrderByEventIdAscNameAsc().stream()
                .collect(Collectors.groupingBy(participant -> participant.getEvent().getId(), LinkedHashMap::new, Collectors.collectingAndThen(Collectors.counting(), Long::intValue)));

        Map<Long, Integer> roomCountByEvent = roomRepository.findAllByOrderByEventIdAscRoomNoAsc().stream()
                .collect(Collectors.groupingBy(room -> room.getEvent().getId(), LinkedHashMap::new, Collectors.collectingAndThen(Collectors.counting(), Long::intValue)));

        Map<Long, List<MaterialAggregate>> totalStatsByEvent = materialStatSnapshotRepository
                .findAllByOrderByEventIdAscStatScopeAscMaterialNameAsc().stream()
                .filter(snapshot -> SCOPE_TOTAL.equals(snapshot.getStatScope()))
                .collect(Collectors.groupingBy(snapshot -> snapshot.getEvent().getId(), LinkedHashMap::new, Collectors.mapping(
                        snapshot -> new MaterialAggregate(snapshot.getMaterialName(), snapshot.getTotalQty(), snapshot.getUnit()),
                        Collectors.collectingAndThen(Collectors.toList(), list -> list.stream().limit(3).toList())
                )));

        List<EventMaterialSummary> result = events.stream()
                .map(event -> new EventMaterialSummary(
                        event,
                        definitionCountByEvent.getOrDefault(event.getId(), 0),
                        participantCountByEvent.getOrDefault(event.getId(), 0),
                        roomCountByEvent.getOrDefault(event.getId(), 0),
                        totalStatsByEvent.getOrDefault(event.getId(), List.of())
                ))
                .filter(summary -> summary.definitionCount() > 0)
                .toList();
        log.info("material dashboard summary total={}ms events={} definitions={} participants={} rooms={} snapshots={}",
                System.currentTimeMillis() - start,
                events.size(),
                definitionCountByEvent.size(),
                participantCountByEvent.size(),
                roomCountByEvent.size(),
                totalStatsByEvent.size());
        return result;
    }

    @Transactional
    public List<MaterialStatSnapshot> refreshSnapshots(Long eventId) {
        EventActivity event = eventActivityRepository.findById(eventId)
                .orElseThrow(() -> new IllegalArgumentException("活动不存在"));
        EventMaterialView view = buildEventMaterialView(event);
        materialStatSnapshotRepository.deleteByEventId(eventId);
        List<MaterialStatSnapshot> snapshots = new ArrayList<>();
        snapshots.addAll(toSnapshots(event, view.participantStats(), SCOPE_PARTICIPANT));
        snapshots.addAll(toSnapshots(event, view.roomStats(), SCOPE_ROOM));
        snapshots.addAll(toSnapshots(event, view.totalStats(), SCOPE_TOTAL));
        return materialStatSnapshotRepository.saveAll(snapshots);
    }

    private EventMaterialView buildEventMaterialView(EventActivity event) {
        List<MaterialDefinition> definitions = materialDefinitionRepository.findByEventIdOrderByTargetTypeAscTargetCodeAscMaterialNameAsc(event.getId());
        List<Participant> participants = participantRepository.findAllByOrderByEventIdAscNameAsc().stream()
                .filter(participant -> participant.getEvent().getId().equals(event.getId()))
                .toList();
        List<Room> rooms = roomRepository.findAllByOrderByEventIdAscRoomNoAsc().stream()
                .filter(room -> room.getEvent().getId().equals(event.getId()))
                .toList();

        Map<String, Long> participantBase = participants.stream()
                .collect(Collectors.groupingBy(participant -> participant.getCategory().name(), LinkedHashMap::new, Collectors.counting()));
        Map<String, Long> roomBase = rooms.stream()
                .collect(Collectors.groupingBy(room -> room.getCategory().name(), LinkedHashMap::new, Collectors.counting()));
        Map<String, Long> roomNoBase = rooms.stream()
                .collect(Collectors.toMap(Room::getRoomNo, room -> 1L, Long::sum, LinkedHashMap::new));

        List<MaterialAggregate> participantStats = aggregate(definitions, TARGET_TYPE_PARTICIPANT, participantBase);
        List<MaterialAggregate> roomStats = new ArrayList<>();
        roomStats.addAll(aggregate(definitions, TARGET_TYPE_ROOM, roomBase));
        roomStats.addAll(aggregate(definitions, MaterialTargetType.ROOM, roomNoBase));
        roomStats = mergeTotals(List.of(), roomStats);
        List<MaterialAggregate> totalStats = mergeTotals(participantStats, roomStats);

        return new EventMaterialView(event, definitions, participantBase, roomBase, participantStats, roomStats, totalStats,
                definitions.size(), participants.size(), rooms.size());
    }

    private List<MaterialAggregate> aggregate(List<MaterialDefinition> definitions, MaterialTargetType targetType, Map<String, Long> baseMap) {
        record Key(String materialName, String unit) {}
        Map<Key, BigDecimal> totals = new LinkedHashMap<>();
        for (MaterialDefinition definition : definitions) {
            if (!targetType.equals(definition.getTargetType())) {
                continue;
            }
            long baseQty = baseMap.getOrDefault(definition.getTargetCode(), 0L);
            BigDecimal totalQty = definition.getUnitQty().multiply(BigDecimal.valueOf(baseQty)).setScale(2, RoundingMode.HALF_UP);
            Key key = new Key(definition.getMaterialName(), definition.getUnit());
            totals.merge(key, totalQty, BigDecimal::add);
        }
        return totals.entrySet().stream()
                .map(entry -> new MaterialAggregate(entry.getKey().materialName(), entry.getValue().setScale(2, RoundingMode.HALF_UP), entry.getKey().unit()))
                .sorted(Comparator.comparing(MaterialAggregate::materialName).thenComparing(MaterialAggregate::unit))
                .toList();
    }

    private List<MaterialAggregate> mergeTotals(List<MaterialAggregate> first, List<MaterialAggregate> second) {
        record Key(String materialName, String unit) {}
        Map<Key, BigDecimal> totals = new LinkedHashMap<>();
        List<MaterialAggregate> all = new ArrayList<>();
        all.addAll(first);
        all.addAll(second);
        for (MaterialAggregate aggregate : all) {
            Key key = new Key(aggregate.materialName(), aggregate.unit());
            totals.merge(key, aggregate.totalQty(), BigDecimal::add);
        }
        return totals.entrySet().stream()
                .map(entry -> new MaterialAggregate(entry.getKey().materialName(), entry.getValue().setScale(2, RoundingMode.HALF_UP), entry.getKey().unit()))
                .sorted(Comparator.comparing(MaterialAggregate::materialName).thenComparing(MaterialAggregate::unit))
                .toList();
    }

    private List<MaterialStatSnapshot> toSnapshots(EventActivity event, List<MaterialAggregate> aggregates, String scope) {
        return aggregates.stream().map(aggregate -> {
            MaterialStatSnapshot snapshot = new MaterialStatSnapshot();
            snapshot.setEvent(event);
            snapshot.setMaterialName(aggregate.materialName());
            snapshot.setTotalQty(aggregate.totalQty());
            snapshot.setUnit(aggregate.unit());
            snapshot.setStatScope(scope);
            return snapshot;
        }).toList();
    }

    private String normalizeTargetCode(MaterialTargetType type, String targetCode) {
        String value = requireText(targetCode, "适用编码不能为空").toUpperCase();
        if (type == MaterialTargetType.ROOM) {
            return value;
        }
        try {
            ParticipantCategory.valueOf(value);
            return value;
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("适用编码必须是有效的类别");
        }
    }

    private BigDecimal normalizeQty(BigDecimal qty) {
        if (qty == null || qty.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("单份数量必须大于 0");
        }
        return qty.setScale(2, RoundingMode.HALF_UP);
    }

    private String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }

    public record MaterialDefinitionForm(Long eventId,
                                         MaterialTargetType targetType,
                                         String targetCode,
                                         String materialName,
                                         BigDecimal unitQty,
                                         String unit) {
    }

    public record MaterialAggregate(String materialName, BigDecimal totalQty, String unit) {
    }

    public record EventMaterialView(EventActivity event,
                                    List<MaterialDefinition> definitions,
                                    Map<String, Long> participantBaseMap,
                                    Map<String, Long> roomBaseMap,
                                    List<MaterialAggregate> participantStats,
                                    List<MaterialAggregate> roomStats,
                                    List<MaterialAggregate> totalStats,
                                    int definitionCount,
                                    int participantCount,
                                    int roomCount) {
    }

    public record EventMaterialSummary(EventActivity event,
                                       int definitionCount,
                                       int participantCount,
                                       int roomCount,
                                       List<MaterialAggregate> totalStats) {
    }

    public record MaterialPageView(List<EventActivity> events,
                                   ParticipantCategory[] categories,
                                   MaterialTargetType[] targetTypes,
                                   List<MaterialDefinition> definitions,
                                   List<EventMaterialView> eventViews,
                                   List<EventMaterialView> activeEventViews,
                                   List<EventActivity> eventsWithoutDefinitions,
                                   long eventCountWithDefinitions,
                                   long dashboardLinkedEventCount) {
    }
}
