package vn.huce.repository.jpa;

import java.time.LocalDateTime;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "notifications")
public class NotificationEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private long userId;
    private String message;

    @Column(insertable = false)
    private LocalDateTime createdAt;

    private LocalDateTime readAt;

    protected NotificationEntity() {
    }

    public NotificationEntity(long userId, String message) {
        this.userId = userId;
        this.message = message;
    }
}
