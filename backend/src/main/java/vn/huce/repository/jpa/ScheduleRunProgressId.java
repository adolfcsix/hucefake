package vn.huce.repository.jpa;

import java.io.Serializable;

public record ScheduleRunProgressId(long runId, int generation) implements Serializable {
}
