package vn.huce.repository.jpa;

import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface AccountJpaRepository extends Repository<AccountEntity, Long> {
    interface LoginAccount {
        long getId();
        String getUsername();
        String getPasswordHash();
        String getStatus();
        String getRole();
        Long getStaffId();
        Long getUnitId();
    }

    @Query("""
            select account.id as id, account.username as username, account.passwordHash as passwordHash,
                   account.status as status, role.code as role, staff.id as staffId, staff.unitId as unitId
            from AccountEntity account
            join RoleEntity role on role.roleId = account.roleId
            left join StaffProfileEntity staff on staff.userId = account.id and staff.status = 'ACTIVE'
            where account.username = :username
            """)
    Optional<LoginAccount> findByUsername(@Param("username") String username);
}
