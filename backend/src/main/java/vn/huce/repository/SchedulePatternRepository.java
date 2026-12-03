package vn.huce.repository;

import org.springframework.stereotype.Repository;
import vn.huce.exception.ApiFailure;
import vn.huce.model.PatternDraft;
import vn.huce.model.SchedulePatternSnapshot;
import vn.huce.repository.jpa.SchedulePatternEntity;
import vn.huce.repository.jpa.SchedulePatternJpaRepository;

@Repository
public class SchedulePatternRepository {
    private final SchedulePatternJpaRepository patterns;

    public SchedulePatternRepository(SchedulePatternJpaRepository patterns) {
        this.patterns = patterns;
    }

    public SchedulePatternSnapshot find(long patternId) {
        return patterns.findSnapshot(patternId).orElseThrow(SchedulePatternRepository::notFound);
    }

    public SchedulePatternSnapshot findWithCampus(long patternId) {
        return patterns.findWithCampus(patternId).orElseThrow(SchedulePatternRepository::notFound);
    }

    public long insert(PatternDraft draft, long actorId) {
        return patterns.saveAndFlush(new SchedulePatternEntity(draft, actorId, null)).id();
    }

    public long update(long patternId, PatternDraft draft) {
        int updated = patterns.updateManual(patternId, draft.roomId(), (short) draft.dayOfWeek(),
                (short) draft.periodFrom(), draft.effectiveFrom(), draft.effectiveTo());
        if (updated == 0) {
            throw notFound();
        }
        return patternId;
    }

    public void delete(long patternId) {
        patterns.deletePattern(patternId);
    }

    private static ApiFailure notFound() {
        return new ApiFailure(404, "NOT_FOUND", "Không tìm thấy dữ liệu.");
    }
}
