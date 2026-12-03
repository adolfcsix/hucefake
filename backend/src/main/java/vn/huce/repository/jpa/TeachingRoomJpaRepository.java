package vn.huce.repository.jpa;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;

public interface TeachingRoomJpaRepository extends Repository<TeachingRoomEntity, Long> {
    record Campus(long campusId) {
    }

    record Room(long id, long campusId, String code, String name, int capacity, String type, String status) {
    }

    List<Room> findAllByOrderByCodeAsc();

    Optional<Campus> findRoomById(long id);

    TeachingRoomEntity saveAndFlush(TeachingRoomEntity room);

    @Transactional
    @Modifying
    @Query("""
            update TeachingRoomEntity set code = :code, name = :name, capacity = :capacity, type = :type, status = :status
            where id = :id
            """)
    int updateDetails(long id, String code, String name, int capacity, String type, String status);
}
