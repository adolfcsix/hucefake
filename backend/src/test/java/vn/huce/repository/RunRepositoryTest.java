package vn.huce.repository;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.huce.repository.jpa.SchedulePatternJpaRepository;
import vn.huce.repository.jpa.ScheduleRunItemJpaRepository;
import vn.huce.repository.jpa.ScheduleRunJpaRepository;
import vn.huce.repository.jpa.ScheduleRunProgressJpaRepository;

import static org.mockito.Mockito.*;

class RunRepositoryTest {
    private final ScheduleRunJpaRepository runs = mock(ScheduleRunJpaRepository.class);
    private final ScheduleRunProgressJpaRepository history = mock(ScheduleRunProgressJpaRepository.class);
    private final RunRepository repository = new RunRepository(
            new SqlStore(mock(JdbcTemplate.class)), runs, mock(ScheduleRunItemJpaRepository.class), history,
            mock(SchedulePatternJpaRepository.class));

    @Test
    void terminalOrMissingRunCannotReceiveLateProgress() {
        when(runs.advanceProgress(7L, 10)).thenReturn(0);

        repository.recordProgress(7L, 10, 1, 2.5);

        verify(runs).advanceProgress(7L, 10);
        verifyNoMoreInteractions(runs, history);
    }

    @Test
    void acceptedProgressWritesHistoryAfterGuardedUpdate() {
        when(runs.advanceProgress(7L, 10)).thenReturn(1);

        repository.recordProgress(7L, 10, 1, 2.5);

        var order = inOrder(runs, history);
        order.verify(runs).advanceProgress(7L, 10);
        order.verify(history).upsert(7L, 10, 1, BigDecimal.valueOf(2.5));
        order.verifyNoMoreInteractions();
    }

    @Test
    void staleGenerationDoesNotWriteHistory() {
        when(runs.advanceProgress(7L, 5)).thenReturn(0);

        repository.recordProgress(7L, 5, 0, 1.0);

        verify(runs).advanceProgress(7L, 5);
        verifyNoMoreInteractions(runs, history);
    }
}
