package vn.huce.repository.jpa;

import vn.huce.model.RoomDraft;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "teaching_rooms")
public class TeachingRoomEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private long campusId;
    private String code;
    private String name;
    private int capacity;
    private String type;
    private String status;

    protected TeachingRoomEntity() {
    }

    public TeachingRoomEntity(RoomDraft draft) {
        campusId = draft.campusId();
        code = draft.code();
        name = draft.name();
        capacity = Math.toIntExact(draft.capacity());
        type = draft.type();
        status = draft.status();
    }

    public long id() {
        return id;
    }
}
